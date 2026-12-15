package com.campussync.entity;

import com.campussync.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Tracks payment attempts for an ExamFee.
 *
 * Stores the original examination fee in INR and a separate
 * PayPal payment amount in USD.
 *
 * The exchange rate is stored as a snapshot so that future
 * configuration changes do not affect existing payment attempts.
 */
@Entity
@Table(name = "exam_payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "exam_payment_id")
    private Long examPaymentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exam_fee_id", nullable = false)
    private ExamFee examFee;

    @Column(name = "transaction_reference", nullable = false,
            unique = true, length = 100)
    private String transactionReference;

    @Column(name = "gateway_name", nullable = false, length = 30)
    @Builder.Default
    private String gatewayName = "PAYPAL";

    @Column(name = "gateway_order_id", unique = true, length = 100)
    private String gatewayOrderId;

    @Column(name = "gateway_transaction_id", unique = true, length = 100)
    private String gatewayTransactionId;

    /**
     * Original examination fee amount in INR.
     * Retained as "amount" for compatibility with existing DTOs.
     */
    @Column(name = "amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    /**
     * Currency of the original examination fee.
     */
    @Column(name = "original_currency", nullable = false, length = 3)
    @Builder.Default
    private String originalCurrency = "INR";

    /**
     * INR required for one USD at the time of payment initiation.
     */
    @Column(name = "exchange_rate", nullable = false,
            precision = 12, scale = 6)
    private BigDecimal exchangeRate;

    /**
     * Converted amount to be sent to PayPal.
     */
    @Column(name = "gateway_amount", nullable = false,
            precision = 10, scale = 2)
    private BigDecimal gatewayAmount;

    /**
     * Currency accepted by the payment gateway.
     */
    @Column(name = "gateway_currency", nullable = false, length = 3)
    @Builder.Default
    private String gatewayCurrency = "USD";

    @Column(name = "payment_method", length = 50)
    private String paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "initiated_at", nullable = false, updatable = false)
    private LocalDateTime initiatedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @PrePersist
    protected void onCreate() {

        if (this.initiatedAt == null) {
            this.initiatedAt = LocalDateTime.now();
        }

        if (this.status == null) {
            this.status = PaymentStatus.PENDING;
        }

        if (this.gatewayName == null || this.gatewayName.isBlank()) {
            this.gatewayName = "PAYPAL";
        }

        if (this.originalCurrency == null) {
            this.originalCurrency = "INR";
        }

        if (this.gatewayCurrency == null) {
            this.gatewayCurrency = "USD";
        }
    }
}
