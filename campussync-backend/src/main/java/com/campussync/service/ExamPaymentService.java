package com.campussync.service;

import com.campussync.dto.paypal.PayPalCaptureResponse;
import com.campussync.dto.paypal.PayPalOrderRequest;
import com.campussync.dto.paypal.PayPalOrderResponse;
import com.campussync.dto.request.ExamPaymentInitiationRequestDTO;
import com.campussync.dto.response.ExamPaymentHistoryResponseDTO;
import com.campussync.dto.response.ExamPaymentResponseDTO;

import com.campussync.entity.ExamFee;
import com.campussync.entity.ExamPayment;
import com.campussync.entity.ExaminationForm;

import com.campussync.enums.ExamFeeStatus;
import com.campussync.enums.ExaminationFormStatus;
import com.campussync.enums.PaymentStatus;

import com.campussync.exception.ResourceNotFoundException;

import com.campussync.repository.ExamFeeRepository;
import com.campussync.repository.ExamPaymentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExamPaymentService {

    private static final String DEFAULT_GATEWAY = "PAYPAL";

    private static final String ORIGINAL_CURRENCY = "INR";

    private static final String GATEWAY_CURRENCY = "USD";

    private final ExamFeeRepository examFeeRepository;

    private final ExamPaymentRepository examPaymentRepository;

    private final ExamPaymentPersistenceService examPaymentPersistenceService;

    private final PayPalAuthService payPalAuthService;

    private final RestClient paypalRestClient;

    @Value("${paypal.inr-to-usd-rate}")
    private BigDecimal inrToUsdRate;

    @Value("${paypal.return-url}")
    private String paypalReturnUrl;

    @Value("${paypal.cancel-url}")
    private String paypalCancelUrl;

    /**
     * Initiates examination fee payment and creates
     * a PayPal Sandbox order.
     */
    public ExamPaymentResponseDTO initiatePayment(
            Long formId,
            ExamPaymentInitiationRequestDTO request,
            String studentEmail) {

        ExamFee examFee = examFeeRepository
                .findByExaminationFormIdForUpdate(formId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Examination fee not found for form: " + formId
                        )
                );

        ExaminationForm form = examFee.getExaminationForm();

        validateStudentOwnership(form, studentEmail);

        if (form.getStatus() != ExaminationFormStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "Examination fee payment can only be initiated for submitted forms"
            );
        }

        if (examFee.getStatus() == ExamFeeStatus.PAID
                || examPaymentRepository.existsByExamFeeAndStatus(
                        examFee, PaymentStatus.SUCCESS)) {

            throw new IllegalStateException(
                    "Examination fee has already been paid"
            );
        }

        ExamPayment existingPayment = examPaymentRepository
                .findFirstByExamFeeAndStatusOrderByInitiatedAtDesc(
                        examFee,
                        PaymentStatus.PENDING
                )
                .orElse(null);

        if (existingPayment != null) {

            String existingOrderId = existingPayment.getGatewayOrderId();

            // Previous attempt has no PayPal order ID.
            if (existingOrderId == null || existingOrderId.isBlank()) {
                return mapToResponse(existingPayment, null);
            }

            try {

                // Retrieve the existing PayPal order.
                PayPalOrderResponse paypalOrder =
                        getPayPalOrder(existingOrderId);

                if (paypalOrder == null
                        || !existingOrderId.equals(paypalOrder.id())) {

                    return mapToResponse(existingPayment, null);
                }

                String paypalStatus = paypalOrder.status();

                // Order is waiting for student approval.
                if ("CREATED".equalsIgnoreCase(paypalStatus)
                        || "PAYER_ACTION_REQUIRED".equalsIgnoreCase(paypalStatus)) {

                    String approvalUrl = paypalOrder.getApprovalUrl();

                    return mapToResponse(existingPayment, approvalUrl);
                }

                // Student has approved the order.
                // Capture implementation will handle this later.
                if ("APPROVED".equalsIgnoreCase(paypalStatus)) {
                    return mapToResponse(existingPayment, null);
                }

                // PayPal reports the order as completed.
                // Do not mark our payment SUCCESS without capture verification.
                if ("COMPLETED".equalsIgnoreCase(paypalStatus)) {
                    return mapToResponse(existingPayment, null);
                }

                // PayPal order was voided.
                if ("VOIDED".equalsIgnoreCase(paypalStatus)) {

                    examPaymentPersistenceService.markPaymentFailed(
                            existingPayment.getExamPaymentId(),
                            "Previous PayPal order was voided"
                    );

                    // Continue below and create a new payment attempt.
                } else {

                    // Unknown status: preserve PENDING.
                    return mapToResponse(existingPayment, null);
                }

            } catch (RestClientException exception) {

                // PayPal could not be reached.
                // Preserve the existing payment to prevent duplicates.
                return mapToResponse(existingPayment, null);
            }
        }

        BigDecimal originalAmount = examFee.getTotalAmount();

        if (originalAmount == null
                || originalAmount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "No payable examination fee amount due"
            );
        }

        validateExchangeRate();

        BigDecimal gatewayAmount = originalAmount.divide(
                inrToUsdRate,
                2,
                RoundingMode.HALF_UP
        );

        if (gatewayAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "Converted PayPal amount must be greater than zero"
            );
        }

        String paymentMethod = (request != null
                && request.getPaymentMethod() != null
                && !request.getPaymentMethod().isBlank())
                ? request.getPaymentMethod().trim().toUpperCase()
                : DEFAULT_GATEWAY;

        // Step 1: Create internal payment record.
        ExamPayment payment = ExamPayment.builder()
                .examFee(examFee)
                .transactionReference(generateTransactionReference())
                .gatewayName(DEFAULT_GATEWAY)
                .amount(originalAmount)
                .originalCurrency(ORIGINAL_CURRENCY)
                .exchangeRate(inrToUsdRate)
                .gatewayAmount(gatewayAmount)
                .gatewayCurrency(GATEWAY_CURRENCY)
                .paymentMethod(paymentMethod)
                .status(PaymentStatus.PENDING)
                .build();

        ExamPayment savedPayment =
                examPaymentPersistenceService.savePendingPayment(payment);

        // Step 2: Create PayPal order.
        try {

            PayPalOrderResponse paypalOrder =
                    createPayPalOrder(savedPayment);

            // Step 3: Validate PayPal response.
            if (paypalOrder == null
                    || paypalOrder.id() == null
                    || paypalOrder.id().isBlank()) {

                throw new IllegalStateException(
                        "PayPal did not return a valid order ID"
                );
            }

            String approvalUrl = paypalOrder.getApprovalUrl();

            if (approvalUrl == null || approvalUrl.isBlank()) {

                throw new IllegalStateException(
                        "PayPal approval URL was not returned"
                );
            }

            // Step 4: Save PayPal order ID.
            savedPayment = examPaymentPersistenceService.updateGatewayOrder(
                    savedPayment.getExamPaymentId(),
                    paypalOrder.id()
            );

            return mapToResponse(savedPayment, approvalUrl);

        } catch (RestClientResponseException exception) {

            int statusCode = exception.getStatusCode().value();

            if (statusCode >= 400 && statusCode < 500) {

                savedPayment = examPaymentPersistenceService.markPaymentFailed(
                        savedPayment.getExamPaymentId(),
                        truncateFailureReason(exception.getMessage())
                );

                return mapToResponse(savedPayment, null);
            }

            // Server errors and uncertain outcomes remain PENDING.
            return mapToResponse(savedPayment, null);

        } catch (RestClientException | IllegalStateException exception) {

            // Network errors, timeouts and uncertain responses
            // must not automatically be marked FAILED.
            return mapToResponse(savedPayment, null);
        }
    }

    /**
     * Creates a PayPal Sandbox checkout order.
     */
    private PayPalOrderResponse createPayPalOrder(
            ExamPayment payment) {

        // Step 1: Generate OAuth access token.
        String accessToken = payPalAuthService.generateAccessToken();

        // Step 2: Prepare PayPal order request.
        PayPalOrderRequest orderRequest = new PayPalOrderRequest(
                "CAPTURE",
                List.of(
                        new PayPalOrderRequest.PurchaseUnit(
                                payment.getTransactionReference(),
                                String.valueOf(payment.getExamPaymentId()),
                                new PayPalOrderRequest.Amount(
                                        payment.getGatewayCurrency(),
                                        payment.getGatewayAmount()
                                                .setScale(2, RoundingMode.HALF_UP)
                                                .toPlainString()
                                )
                        )
                ),
                new PayPalOrderRequest.PaymentSource(
                        new PayPalOrderRequest.PayPalPaymentSource(
                                new PayPalOrderRequest.ExperienceContext(
                                        paypalReturnUrl,
                                        paypalCancelUrl,
                                        "PAY_NOW"
                                )
                        )
                )
        );

        // Step 3: Send order creation request to PayPal.
        return paypalRestClient
                .post()
                .uri("/v2/checkout/orders")
                .headers(headers -> {
                    headers.setBearerAuth(accessToken);
                    // Idempotency key for this specific payment attempt.
                    headers.set(
                            "PayPal-Request-Id",
                            payment.getTransactionReference()
                    );
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(orderRequest)
                .retrieve()
                .body(PayPalOrderResponse.class);
    }

    /**
     * Retrieves an existing PayPal order.
     */
    private PayPalOrderResponse getPayPalOrder(String orderId) {

        String accessToken = payPalAuthService.generateAccessToken();

        return paypalRestClient
                .get()
                .uri("/v2/checkout/orders/{orderId}", orderId)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(PayPalOrderResponse.class);
    }

    /**
     * Captures an approved PayPal Sandbox order.
     *
     * This method communicates with PayPal only.
     * Database payment status updates are handled separately.
     */
    private PayPalCaptureResponse capturePayPalOrder(String orderId) {

        String accessToken = payPalAuthService.generateAccessToken();

        return paypalRestClient
                .post()
                .uri("/v2/checkout/orders/{orderId}/capture", orderId)
                .headers(headers -> {
                    headers.setBearerAuth(accessToken);
                    headers.set("PayPal-Request-Id", "CAPTURE-" + orderId);
                })
                .contentType(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(PayPalCaptureResponse.class);
    }

    /**
     * Captures an approved PayPal order and updates
     * the corresponding examination payment.
     *
     * The payment is marked SUCCESS only after
     * successful PayPal capture validation.
     */
    @Transactional
    public ExamPaymentResponseDTO capturePayment(
            String orderId,
            String studentEmail) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "PayPal order ID cannot be empty"
            );
        }

        // Step 1: Find the internal payment using PayPal order ID.
        ExamPayment payment = examPaymentRepository
                .findByGatewayOrderId(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Payment not found for PayPal order: " + orderId
                        )
                );

        // Step 2: Verify student ownership.
        validateStudentOwnership(
                payment.getExamFee().getExaminationForm(),
                studentEmail
        );

        // Step 3: Handle an already successful payment.
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return mapToResponse(payment, null);
        }

        // Step 4: Only pending payments can be captured.
        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new IllegalStateException(
                    "Only pending payments can be captured"
            );
        }

        if (!orderId.equals(payment.getGatewayOrderId())) {
            throw new IllegalStateException(
                    "PayPal order does not match the payment record"
            );
        }

        if (payment.getExamFee().getStatus() == ExamFeeStatus.PAID) {
            throw new IllegalStateException(
                    "Examination fee has already been paid"
            );
        }

        try {

            // Step 5: Verify the current PayPal order status.
            PayPalOrderResponse paypalOrder = getPayPalOrder(orderId);

            if (paypalOrder == null
                    || !orderId.equals(paypalOrder.id())) {

                throw new IllegalStateException(
                        "PayPal order verification failed"
                );
            }

            if (!"APPROVED".equalsIgnoreCase(paypalOrder.status())) {

                throw new IllegalStateException(
                        "PayPal order has not been approved by the student"
                );
            }

            // Step 6: Capture the approved PayPal order.
            PayPalCaptureResponse captureResponse =
                    capturePayPalOrder(orderId);

            // Step 7: Validate the capture response.
            String captureId = validateCaptureResponse(
                    payment,
                    captureResponse
            );

            // Step 8: Update payment and examination fee transactionally.
            ExamPayment successfulPayment =
                    examPaymentPersistenceService.markPaymentSuccessful(
                            payment.getExamPaymentId(),
                            captureId
                    );

            return mapToResponse(successfulPayment, null);

        } catch (RestClientException exception) {

            // A timeout or gateway error may have an uncertain outcome.
            // Preserve PENDING until reconciliation verifies the result.
            return mapToResponse(payment, null);
        }
    }

    /**
     * Validates the PayPal capture response against our saved payment.
     */
    private String validateCaptureResponse(
            ExamPayment payment,
            PayPalCaptureResponse response) {

        if (response == null) {
            throw new IllegalStateException(
                    "PayPal returned an empty capture response"
            );
        }

        if (!Objects.equals(
                payment.getGatewayOrderId(),
                response.id())) {

            throw new IllegalStateException(
                    "PayPal order ID does not match the payment record"
            );
        }

        if (!"COMPLETED".equalsIgnoreCase(response.status())) {
            throw new IllegalStateException(
                    "PayPal order is not completed"
            );
        }

        if (response.purchase_units() == null
                || response.purchase_units().isEmpty()) {

            throw new IllegalStateException(
                    "PayPal capture details are missing"
            );
        }

        PayPalCaptureResponse.Payments payments =
                response.purchase_units().get(0).payments();

        if (payments == null
                || payments.captures() == null
                || payments.captures().isEmpty()) {

            throw new IllegalStateException(
                    "PayPal capture information is missing"
            );
        }

        PayPalCaptureResponse.Capture capture =
                payments.captures().get(0);

        if (capture.id() == null || capture.id().isBlank()) {
            throw new IllegalStateException(
                    "PayPal capture ID is missing"
            );
        }

        if (!"COMPLETED".equalsIgnoreCase(capture.status())) {
            throw new IllegalStateException(
                    "PayPal capture is not completed"
            );
        }

        if (capture.amount() == null) {
            throw new IllegalStateException(
                    "PayPal capture amount is missing"
            );
        }

        if (!Objects.equals(
                payment.getGatewayCurrency(),
                capture.amount().currency_code())) {

            throw new IllegalStateException(
                    "PayPal capture currency does not match"
            );
        }

        BigDecimal capturedAmount;

        try {
            capturedAmount = new BigDecimal(capture.amount().value());
        } catch (NumberFormatException | NullPointerException exception) {
            throw new IllegalStateException(
                    "PayPal returned an invalid capture amount"
            );
        }

        if (capturedAmount.compareTo(payment.getGatewayAmount()) != 0) {
            throw new IllegalStateException(
                    "PayPal capture amount does not match the payment amount"
            );
        }

        return capture.id();
    }

    private void validateExchangeRate() {

        if (inrToUsdRate == null
                || inrToUsdRate.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "PayPal INR-to-USD exchange rate must be greater than zero"
            );
        }
    }

    private String truncateFailureReason(String reason) {

        if (reason == null || reason.isBlank()) {
            return "Unable to create PayPal order";
        }

        return reason.length() > 500
                ? reason.substring(0, 500)
                : reason;
    }

    @Transactional(readOnly = true)
    public List<ExamPaymentHistoryResponseDTO> getStudentPaymentHistory(
            Long formId,
            String studentEmail) {

        ExamFee examFee = examFeeRepository
                .findByExaminationForm_ExaminationFormId(formId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Examination fee not found for form: " + formId
                        )
                );

        validateStudentOwnership(
                examFee.getExaminationForm(),
                studentEmail
        );

        return examPaymentRepository
                .findByExamFeeOrderByInitiatedAtDesc(examFee)
                .stream()
                .map(this::mapToHistoryResponse)
                .toList();
    }

    private void validateStudentOwnership(
            ExaminationForm form,
            String studentEmail) {

        if (form.getStudent() == null
                || form.getStudent().getUser() == null
                || !form.getStudent().getUser().getEmail().equals(studentEmail)) {

            throw new AccessDeniedException(
                    "You can only access examination payments for your own forms"
            );
        }
    }

    private String generateTransactionReference() {

        return "EXAMPAY-"
                + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 16)
                .toUpperCase();
    }

    private ExamPaymentResponseDTO mapToResponse(
            ExamPayment payment,
            String approvalUrl) {

        ExamFee examFee = payment.getExamFee();

        return ExamPaymentResponseDTO.builder()
                .examPaymentId(payment.getExamPaymentId())
                .examFeeId(examFee.getExamFeeId())
                .examinationFormId(
                        examFee.getExaminationForm().getExaminationFormId()
                )
                .transactionReference(payment.getTransactionReference())
                .gatewayName(payment.getGatewayName())
                .gatewayOrderId(payment.getGatewayOrderId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .amount(payment.getAmount())
                .originalCurrency(payment.getOriginalCurrency())
                .exchangeRate(payment.getExchangeRate())
                .gatewayAmount(payment.getGatewayAmount())
                .gatewayCurrency(payment.getGatewayCurrency())
                .approvalUrl(approvalUrl)
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .initiatedAt(payment.getInitiatedAt())
                .completedAt(payment.getCompletedAt())
                .failureReason(payment.getFailureReason())
                .build();
    }

    private ExamPaymentHistoryResponseDTO mapToHistoryResponse(
            ExamPayment payment) {

        return ExamPaymentHistoryResponseDTO.builder()
                .examPaymentId(payment.getExamPaymentId())
                .transactionReference(payment.getTransactionReference())
                .gatewayName(payment.getGatewayName())
                .gatewayOrderId(payment.getGatewayOrderId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .initiatedAt(payment.getInitiatedAt())
                .completedAt(payment.getCompletedAt())
                .failureReason(payment.getFailureReason())
                .build();
    }
}
