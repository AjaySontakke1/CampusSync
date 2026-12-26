package com.campussync.service;

import com.campussync.entity.Fee;
import com.campussync.entity.FeeInstallment;
import com.campussync.enums.FeeInstallmentStatus;
import com.campussync.enums.FeeStatus;
import com.campussync.repository.FeeInstallmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeeInstallmentServiceTest {

    @Mock
    private FeeInstallmentRepository installmentRepository;

    @InjectMocks
    private FeeInstallmentService service;

    private Fee fee;

    @BeforeEach
    void setUp() {
        fee = Fee.builder()
                .feeId(1L)
                .totalAmount(new BigDecimal("60000.00"))
                .paidAmount(BigDecimal.ZERO)
                .remainingAmount(new BigDecimal("60000.00"))
                .dueDate(LocalDate.now().plusMonths(3))
                .status(FeeStatus.PENDING)
                .build();
    }

    @Test
    void generateInstallmentsForFee_evenAmount_splitsExactly5050() {
        when(installmentRepository.existsByFee(fee)).thenReturn(false);
        when(installmentRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<FeeInstallment> result = service.generateInstallmentsForFee(fee);

        assertEquals(2, result.size());

        FeeInstallment first = result.get(0);
        FeeInstallment second = result.get(1);

        assertEquals(1, first.getInstallmentNumber());
        assertEquals(new BigDecimal("30000.00"), first.getAmount());
        assertEquals(new BigDecimal("30000.00"), first.getRemainingAmount());
        assertEquals(LocalDate.now(), first.getDueDate());
        assertEquals(FeeInstallmentStatus.PENDING, first.getStatus());

        assertEquals(2, second.getInstallmentNumber());
        assertEquals(new BigDecimal("30000.00"), second.getAmount());
        assertEquals(new BigDecimal("30000.00"), second.getRemainingAmount());
        assertEquals(fee.getDueDate(), second.getDueDate());
        assertEquals(FeeInstallmentStatus.PENDING, second.getStatus());
    }

    @Test
    void generateInstallmentsForFee_oddCentAmount_preservesExactTotalOnInstallment2() {
        fee.setTotalAmount(new BigDecimal("100.01"));
        fee.setRemainingAmount(new BigDecimal("100.01"));

        when(installmentRepository.existsByFee(fee)).thenReturn(false);
        when(installmentRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<FeeInstallment> result = service.generateInstallmentsForFee(fee);

        assertEquals(new BigDecimal("50.01"), result.get(0).getAmount());
        assertEquals(new BigDecimal("50.00"), result.get(1).getAmount());
        assertEquals(
                fee.getTotalAmount(),
                result.get(0).getAmount().add(result.get(1).getAmount())
        );
    }

    @Test
    void generateInstallmentsForFee_customFirstDueDate_usesConfiguredDate() {
        LocalDate customFirstDate = LocalDate.now().plusWeeks(2);

        when(installmentRepository.existsByFee(fee)).thenReturn(false);
        when(installmentRepository.saveAll(anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<FeeInstallment> result =
                service.generateInstallmentsForFee(fee, customFirstDate);

        assertEquals(customFirstDate, result.get(0).getDueDate());
        assertEquals(fee.getDueDate(), result.get(1).getDueDate());
    }

    @Test
    void generateInstallmentsForFee_firstDueDateAfterFinalDueDate_throwsIllegalArgument() {
        LocalDate invalidFirstDate = fee.getDueDate().plusDays(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.generateInstallmentsForFee(fee, invalidFirstDate)
        );
        verify(installmentRepository, never()).saveAll(anyList());
    }

    @Test
    void generateInstallmentsForFee_alreadyGenerated_throwsIllegalState() {
        when(installmentRepository.existsByFee(fee)).thenReturn(true);

        assertThrows(
                IllegalStateException.class,
                () -> service.generateInstallmentsForFee(fee)
        );
        verify(installmentRepository, never()).saveAll(anyList());
    }
}
