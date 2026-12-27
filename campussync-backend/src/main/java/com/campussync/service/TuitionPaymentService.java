package com.campussync.service;

import com.campussync.dto.paypal.PayPalOrderRequest;
import com.campussync.dto.paypal.PayPalOrderResponse;
import com.campussync.dto.request.TuitionPaymentInitiationRequestDTO;
import com.campussync.dto.response.TuitionPaymentResponseDTO;
import com.campussync.entity.FeeInstallment;
import com.campussync.entity.Payment;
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
import java.time.Duration;
import java.time.LocalDateTime;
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

    /**
     * Initiates an installment payment or reuses an active PENDING payment
     * so simultaneous Student and Parent requests never create duplicate orders.
     */
    public TuitionPaymentResponseDTO initiateInstallmentPayment(
            Long installmentId,
            TuitionPaymentInitiationRequestDTO request,
            String requesterEmail) {

        BigDecimal requestedAmount = request != null ? request.getAmount() : null;
        String paymentMethod = request != null ? request.getPaymentMethod() : null;

        PendingPaymentResult preparation = persistenceService.prepareOrGetPendingPayment(
                installmentId,
                requesterEmail,
                requestedAmount,
                paymentMethod,
                inrToUsdRate);

        Payment payment = preparation.payment();

        if (!preparation.createdNew()) {
            String existingOrderId = payment.getGatewayOrderId();

            if (existingOrderId == null || existingOrderId.isBlank()) {
                boolean staleWithoutOrder = payment.getPaymentDate() != null
                        && Duration.between(payment.getPaymentDate(), LocalDateTime.now()).getSeconds() > 30;

                if (!staleWithoutOrder) {
                    return mapToResponse(
                            payment,
                            null,
                            true,
                            "An active payment session is already being prepared for this installment");
                }

                // Previous attempt had no saved PayPal order; retry safely using its PayPal-Request-Id
                return createAndAttachPayPalOrder(payment, true);
            }

            try {
                PayPalOrderResponse paypalOrder = getPayPalOrder(existingOrderId);

                if (paypalOrder == null || !existingOrderId.equals(paypalOrder.id())) {
                    return mapToResponse(
                            payment,
                            null,
                            true,
                            "Existing pending payment session preserved");
                }

                String paypalStatus = paypalOrder.status();

                if ("CREATED".equalsIgnoreCase(paypalStatus)
                        || "PAYER_ACTION_REQUIRED".equalsIgnoreCase(paypalStatus)) {
                    return mapToResponse(
                            payment,
                            paypalOrder.getApprovalUrl(),
                            true,
                            "Existing pending payment session reused");
                }

                if ("APPROVED".equalsIgnoreCase(paypalStatus)
                        || "COMPLETED".equalsIgnoreCase(paypalStatus)) {
                    return mapToResponse(
                            payment,
                            null,
                            true,
                            "Existing payment has already been approved and is awaiting verification");
                }

                if ("VOIDED".equalsIgnoreCase(paypalStatus)) {
                    persistenceService.markPaymentFailed(
                            payment.getPaymentId(),
                            "Previous PayPal order was voided");

                    PendingPaymentResult replacement = persistenceService.prepareOrGetPendingPayment(
                            installmentId,
                            requesterEmail,
                            requestedAmount,
                            paymentMethod,
                            inrToUsdRate);

                    return createAndAttachPayPalOrder(
                            replacement.payment(),
                            !replacement.createdNew());
                }

                return mapToResponse(
                        payment,
                        null,
                        true,
                        "Existing pending payment session preserved");

            } catch (RestClientResponseException exception) {
                if (exception.getStatusCode().value() == 404) {
                    persistenceService.markPaymentFailed(
                            payment.getPaymentId(),
                            "Previous PayPal order expired or was not found");

                    PendingPaymentResult replacement = persistenceService.prepareOrGetPendingPayment(
                            installmentId,
                            requesterEmail,
                            requestedAmount,
                            paymentMethod,
                            inrToUsdRate);

                    return createAndAttachPayPalOrder(
                            replacement.payment(),
                            !replacement.createdNew());
                }

                return mapToResponse(
                        payment,
                        null,
                        true,
                        "Existing pending payment session preserved due to gateway error");

            } catch (RestClientException exception) {
                return mapToResponse(
                        payment,
                        null,
                        true,
                        "Existing pending payment session preserved while PayPal is unreachable");
            }
        }

        return createAndAttachPayPalOrder(payment, false);
    }

    private TuitionPaymentResponseDTO createAndAttachPayPalOrder(
            Payment payment,
            boolean reusedExisting) {

        try {
            PayPalOrderResponse paypalOrder = createPayPalOrder(payment);

            if (paypalOrder == null
                    || paypalOrder.id() == null
                    || paypalOrder.id().isBlank()) {
                throw new IllegalStateException("PayPal did not return a valid order ID");
            }

            String approvalUrl = paypalOrder.getApprovalUrl();
            if (approvalUrl == null || approvalUrl.isBlank()) {
                throw new IllegalStateException("PayPal approval URL was not returned");
            }

            Payment updated = persistenceService.updateGatewayOrder(
                    payment.getPaymentId(),
                    paypalOrder.id());

            return mapToResponse(
                    updated,
                    approvalUrl,
                    reusedExisting,
                    reusedExisting
                            ? "Existing pending payment session resumed"
                            : "PayPal payment order created");

        } catch (RestClientResponseException exception) {
            int statusCode = exception.getStatusCode().value();

            if (statusCode >= 400 && statusCode < 500) {
                Payment failed = persistenceService.markPaymentFailed(
                        payment.getPaymentId(),
                        exception.getMessage());

                return mapToResponse(
                        failed,
                        null,
                        reusedExisting,
                        "PayPal rejected order creation");
            }

            return mapToResponse(
                    payment,
                    null,
                    reusedExisting,
                    "PayPal order status is pending confirmation");

        } catch (RestClientException | IllegalStateException exception) {
            return mapToResponse(
                    payment,
                    null,
                    reusedExisting,
                    "PayPal order status is pending confirmation");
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
                    headers.set("PayPal-Request-Id", payment.getTransactionId());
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

    private TuitionPaymentResponseDTO mapToResponse(
            Payment payment,
            String approvalUrl,
            boolean reusedExisting,
            String message) {

        FeeInstallment installment = payment.getInstallment();

        return TuitionPaymentResponseDTO.builder()
                .paymentId(payment.getPaymentId())
                .feeId(payment.getFee().getFeeId())
                .installmentId(installment != null ? installment.getInstallmentId() : null)
                .installmentNumber(installment != null ? installment.getInstallmentNumber() : null)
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
