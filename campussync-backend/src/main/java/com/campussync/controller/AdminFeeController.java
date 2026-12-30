package com.campussync.controller;

import com.campussync.dto.request.FeeConcessionDecisionDTO;
import com.campussync.dto.request.OfflineFeePaymentRequestDTO;
import com.campussync.dto.response.FeeConcessionResponseDTO;
import com.campussync.dto.response.TuitionPaymentReceiptResponseDTO;
import com.campussync.entity.Fee;
import com.campussync.entity.FeeInstallment;
import com.campussync.entity.Payment;
import com.campussync.entity.Student;
import com.campussync.service.FeeConcessionService;
import com.campussync.service.TuitionPaymentPersistenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/fees")
@RequiredArgsConstructor
public class AdminFeeController {

    private final FeeConcessionService feeConcessionService;
    private final TuitionPaymentPersistenceService tuitionPaymentPersistenceService;

    @GetMapping("/concessions/pending")
    @PreAuthorize("hasAuthority('FEE_CONCESSION_VIEW')")
    public ResponseEntity<List<FeeConcessionResponseDTO>> getPendingConcessions() {

        return ResponseEntity.ok(
                feeConcessionService.getPendingRequests()
        );
    }

    @PutMapping("/concessions/{id}/decision")
    @PreAuthorize("hasAuthority('FEE_CONCESSION_APPROVE')")
    public ResponseEntity<FeeConcessionResponseDTO> decideConcession(
            @PathVariable Long id,
            @Valid @RequestBody FeeConcessionDecisionDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                feeConcessionService.decideConcession(
                        id,
                        request,
                        authentication.getName()
                )
        );
    }

    @PostMapping("/installments/{installmentId}/offline-payment")
    @PreAuthorize("hasAuthority('FEE_PAYMENT_RECORD_OFFLINE')")
    public ResponseEntity<TuitionPaymentReceiptResponseDTO> recordOfflinePayment(
            @PathVariable Long installmentId,
            @Valid @RequestBody OfflineFeePaymentRequestDTO request,
            Authentication authentication) {

        Payment payment = tuitionPaymentPersistenceService.recordOfflinePayment(
                installmentId,
                request.getPaymentMethod(),
                request.getTransactionId(),
                request.getRemarks(),
                authentication.getName()
        );

        FeeInstallment installment = payment.getInstallment();
        Fee fee = payment.getFee();
        Student student = fee.getStudent();

        TuitionPaymentReceiptResponseDTO response =
                TuitionPaymentReceiptResponseDTO.builder()
                        .paymentId(payment.getPaymentId())
                        .receiptNumber(payment.getReceiptNumber())
                        .studentName(
                                student.getUser().getFirstName() + " "
                                        + student.getUser().getLastName()
                        )
                        .registrationNumber(student.getRegistrationNumber())
                        .courseName(
                                fee.getCourse() != null
                                        ? fee.getCourse().getCourseName()
                                        : null
                        )
                        .semesterName(
                                fee.getSemester() != null
                                        ? fee.getSemester().getSemesterName()
                                        : null
                        )
                        .installmentNumber(installment.getInstallmentNumber())
                        .amount(payment.getAmount())
                        .currency(payment.getOriginalCurrency())
                        .paymentDate(payment.getCompletedAt())
                        .paymentMethod(payment.getPaymentMethod())
                        .transactionId(payment.getTransactionId())
                        .gatewayTransactionId(payment.getGatewayTransactionId())
                        .status(payment.getStatus())
                        .build();

        return ResponseEntity.ok(response);
    }
}
