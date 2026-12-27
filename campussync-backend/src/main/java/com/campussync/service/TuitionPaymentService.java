package com.campussync.service;

import com.campussync.dto.paypal.PayPalCaptureResponse;
import com.campussync.dto.paypal.PayPalOrderRequest;
import com.campussync.dto.paypal.PayPalOrderResponse;
import com.campussync.dto.request.TuitionPaymentInitiationRequestDTO;
import com.campussync.dto.response.TuitionPaymentResponseDTO;
import com.campussync.entity.FeeInstallment;
import com.campussync.entity.Payment;
import com.campussync.enums.PaymentStatus;
import com.campussync.service.TuitionPaymentPersistenceService.PendingPaymentResult;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TuitionPaymentService {

    private final TuitionPaymentPersistenceService persistenceService;

    private final PayPalAuthService payPalAuthService;

    private final RestClient paypalRestClient;

    @Value("${paypal.inr-to-usd-rate}")
    private BigDecimal inrToUsdRate;

    @Value("${paypal.return-url}")
    private String paypalReturnUrl;

    @Value("${paypal.cancel-url}")
    private String paypalCancelUrl;

    public TuitionPaymentResponseDTO initiateInstallmentPayment(
            Long installmentId,
            TuitionPaymentInitiationRequestDTO request,
            String requesterEmail) {

        BigDecimal requestedAmount =
                request != null ? request.getAmount() : null;

        String paymentMethod =
                request != null ? request.getPaymentMethod() : null;

        // 1. Create or retrieve the internal payment.
        PendingPaymentResult preparation =
                persistenceService.prepareOrGetPendingPayment(
                        installmentId,
                        requesterEmail,
                        requestedAmount,
                        paymentMethod,
                        inrToUsdRate
                );

        Payment payment = preparation.payment();

        // 2. Reuse the existing PayPal order if available.
        String existingOrderId = payment.getGatewayOrderId();

        if (existingOrderId != null && !existingOrderId.isBlank()) {
            return handleExistingOrder(payment, existingOrderId, requesterEmail);
        }

        // 3. Create an order using the same Payment ID and
        // transaction reference for every retry.
        return createAndAttachPayPalOrder(
                payment,
                !preparation.createdNew()
        );
    }

    public TuitionPaymentResponseDTO captureInstallmentPayment(
            String orderId,
            String requesterEmail) {

        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException(
                    "PayPal order ID is required"
            );
        }

        // 1. Find payment and verify student/parent access.
        Payment payment = persistenceService.getPaymentForCapture(
                orderId,
                requesterEmail
        );

        // 2. Return existing result for duplicate capture requests.
        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            return mapToResponse(
                    payment,
                    null,
                    true,
                    "Payment was already completed successfully"
            );
        }

        // 3. Verify PayPal order.
        PayPalOrderResponse paypalOrder = getPayPalOrder(orderId);

        if (paypalOrder == null
                || !orderId.equals(paypalOrder.id())) {
            throw new IllegalStateException(
                    "PayPal order verification failed"
            );
        }

        if (!"APPROVED".equalsIgnoreCase(paypalOrder.status())) {
            throw new IllegalStateException(
                    "PayPal payment has not been approved"
            );
        }

        // 4. Capture payment.
        PayPalCaptureResponse captureResponse =
                capturePayPalOrder(orderId);

        // 5. Verify capture response.
        if (captureResponse == null
                || !orderId.equals(captureResponse.id())
                || !"COMPLETED".equalsIgnoreCase(
                        captureResponse.status())) {

            throw new IllegalStateException(
                    "PayPal capture was not completed"
            );
        }

        if (captureResponse.purchase_units() == null
                || captureResponse.purchase_units().size() != 1) {
            throw new IllegalStateException(
                    "Invalid PayPal capture response"
            );
        }

        var payments = captureResponse.purchase_units()
                .get(0).payments();

        if (payments == null
                || payments.captures() == null
                || payments.captures().size() != 1) {
            throw new IllegalStateException(
                    "Invalid PayPal capture details"
            );
        }

        var capture = payments.captures().get(0);

        if (!"COMPLETED".equalsIgnoreCase(capture.status())
                || capture.id() == null
                || capture.amount() == null
                || capture.amount().value() == null
                || capture.amount().currency_code() == null) {
            throw new IllegalStateException(
                    "PayPal capture verification failed"
            );
        }

        BigDecimal capturedAmount;

        try {
            capturedAmount = new BigDecimal(
                    capture.amount().value()
            );
        } catch (NumberFormatException exception) {
            throw new IllegalStateException(
                    "Invalid captured amount from PayPal"
            );
        }

        // 6. Persist verified payment.
        Payment completedPayment = persistenceService.completePayment(
                payment.getPaymentId(),
                orderId,
                capture.id(),
                capturedAmount,
                capture.amount().currency_code()
        );

        // 7. Return completed payment details.
        return mapToResponse(
                completedPayment,
                null,
                false,
                "Tuition installment payment completed successfully"
        );
    }

    private TuitionPaymentResponseDTO handleExistingOrder(
            Payment payment,
            String orderId,
            String requesterEmail) {

        try {
            PayPalOrderResponse paypalOrder = getPayPalOrder(orderId);

            if (paypalOrder == null
                    || !orderId.equals(paypalOrder.id())) {

                return mapToResponse(
                        payment,
                        null,
                        true,
                        "Existing payment is awaiting PayPal verification"
                );
            }

            String status = paypalOrder.status();

            if ("CREATED".equalsIgnoreCase(status)
                    || "PAYER_ACTION_REQUIRED".equalsIgnoreCase(status)) {

                return mapToResponse(
                        payment,
                        paypalOrder.getApprovalUrl(),
                        true,
                        "Existing PayPal payment session reused"
                );
            }

            if ("APPROVED".equalsIgnoreCase(status)
                    || "COMPLETED".equalsIgnoreCase(status)) {

                return mapToResponse(
                        payment,
                        null,
                        true,
                        "Payment is awaiting capture verification"
                );
            }

            if ("VOIDED".equalsIgnoreCase(status)) {

                persistenceService.markPaymentFailed(
                        payment.getPaymentId(),
                        "Previous PayPal order was voided"
                );

                PendingPaymentResult replacement =
                        persistenceService.prepareOrGetPendingPayment(
                                payment.getInstallment().getInstallmentId(),
                                requesterEmail,
                                null,
                                "PAYPAL",
                                inrToUsdRate
                        );

                return createAndAttachPayPalOrder(
                        replacement.payment(),
                        !replacement.createdNew()
                );
            }

            return mapToResponse(
                    payment,
                    null,
                    true,
                    "Existing PayPal order status is being verified"
            );

        } catch (RestClientResponseException exception) {

            if (exception.getStatusCode().value() == 404) {

                persistenceService.markPaymentFailed(
                        payment.getPaymentId(),
                        "PayPal order was not found"
                );

                PendingPaymentResult replacement =
                        persistenceService.prepareOrGetPendingPayment(
                                payment.getInstallment().getInstallmentId(),
                                requesterEmail,
                                null,
                                "PAYPAL",
                                inrToUsdRate
                        );

                return createAndAttachPayPalOrder(
                        replacement.payment(),
                        !replacement.createdNew()
                );
            }

            return mapToResponse(
                    payment,
                    null,
                    true,
                    "Unable to verify existing PayPal order. Please retry."
            );

        } catch (RestClientException exception) {

            return mapToResponse(
                    payment,
                    null,
                    true,
                    "PayPal is temporarily unavailable. Existing payment preserved."
            );
        }
    }

    private TuitionPaymentResponseDTO createAndAttachPayPalOrder(
            Payment payment,
            boolean reusedExisting) {

        try {
            PayPalOrderResponse paypalOrder = createPayPalOrder(payment);

            if (paypalOrder == null
                    || paypalOrder.id() == null
                    || paypalOrder.id().isBlank()) {

                return mapToResponse(
                        payment,
                        null,
                        reusedExisting,
                        "PayPal order creation is awaiting confirmation"
                );
            }

            Payment updated = persistenceService.updateGatewayOrder(
                    payment.getPaymentId(),
                    paypalOrder.id()
            );

            return mapToResponse(
                    updated,
                    paypalOrder.getApprovalUrl(),
                    reusedExisting,
                    reusedExisting
                            ? "Existing payment session recovered"
                            : "PayPal order created successfully"
            );

        } catch (RestClientException exception) {

            // Keep the payment PENDING.
            // Retry using the same PayPal idempotency key.
            return mapToResponse(
                    payment,
                    null,
                    reusedExisting,
                    "PayPal response is uncertain. Existing payment preserved."
            );
        }
    }

    private PayPalOrderResponse createPayPalOrder(Payment payment) {

        String accessToken = payPalAuthService.generateAccessToken();

        PayPalOrderRequest orderRequest = new PayPalOrderRequest(
                "CAPTURE",
                List.of(
                        new PayPalOrderRequest.PurchaseUnit(
                                payment.getTransactionId(),
                                String.valueOf(payment.getPaymentId()),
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

        return paypalRestClient
                .post()
                .uri("/v2/checkout/orders")
                .headers(headers -> {
                    headers.setBearerAuth(accessToken);

                    // Same key for retries of the same Payment ID.
                    headers.set(
                            "PayPal-Request-Id",
                            payment.getTransactionId()
                    );
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(orderRequest)
                .retrieve()
                .body(PayPalOrderResponse.class);
    }

    private PayPalOrderResponse getPayPalOrder(String orderId) {

        String accessToken = payPalAuthService.generateAccessToken();

        return paypalRestClient
                .get()
                .uri("/v2/checkout/orders/{orderId}", orderId)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(PayPalOrderResponse.class);
    }

    private PayPalCaptureResponse capturePayPalOrder(String orderId) {

        String accessToken = payPalAuthService.generateAccessToken();

        return paypalRestClient
                .post()
                .uri("/v2/checkout/orders/{orderId}/capture", orderId)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .contentType(MediaType.APPLICATION_JSON)
                .body("{}")
                .retrieve()
                .body(PayPalCaptureResponse.class);
    }

    private TuitionPaymentResponseDTO mapToResponse(
            Payment payment,
            String approvalUrl,
            boolean reusedExisting,
            String message) {

        FeeInstallment installment = payment.getInstallment();

        return TuitionPaymentResponseDTO.builder()
                .paymentId(payment.getPaymentId())
                .feeId(payment.getFee().getFeeId())
                .installmentId(
                        installment != null
                                ? installment.getInstallmentId()
                                : null
                )
                .installmentNumber(
                        installment != null
                                ? installment.getInstallmentNumber()
                                : null
                )
                .transactionReference(payment.getTransactionId())
                .receiptNumber(payment.getReceiptNumber())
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
                .reusedExistingOrder(reusedExisting)
                .message(message)
                .paymentDate(payment.getPaymentDate())
                .completedAt(payment.getCompletedAt())
                .failureReason(payment.getFailureReason())
                .build();
    }
}
