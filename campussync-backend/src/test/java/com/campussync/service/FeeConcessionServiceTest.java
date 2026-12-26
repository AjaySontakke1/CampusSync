package com.campussync.service;

import com.campussync.dto.response.FeeConcessionResponseDTO;
import com.campussync.entity.Fee;
import com.campussync.entity.FeeConcession;
import com.campussync.entity.Student;
import com.campussync.entity.User;
import com.campussync.enums.FeeConcessionStatus;
import com.campussync.repository.FeeConcessionRepository;
import com.campussync.repository.FeeRepository;
import com.campussync.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeeConcessionServiceTest {

    @Mock
    private FeeConcessionRepository concessionRepository;

    @Mock
    private FeeRepository feeRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private FeeConcessionService service;

    private Student student;
    private Fee fee;
    private User adminUser;

    @BeforeEach
    void setUp() {
        User studentUser = User.builder()
                .id(1L)
                .email("student@campussync.edu")
                .build();

        student = Student.builder()
                .studentId(10L)
                .user(studentUser)
                .build();

        fee = Fee.builder()
                .feeId(20L)
                .student(student)
                .totalAmount(new BigDecimal("60000.00"))
                .remainingAmount(new BigDecimal("50000.00"))
                .build();

        adminUser = User.builder()
                .id(2L)
                .email("accounts@campussync.edu")
                .build();
    }

    @Test
    void getMyRequests_returnsOwnApprovedRejectedAndPendingRequests() {
        FeeConcession approved = FeeConcession.builder()
                .concessionId(1L)
                .fee(fee)
                .amount(new BigDecimal("5000.00"))
                .reason("Merit concession")
                .status(FeeConcessionStatus.APPROVED)
                .approvedBy(adminUser)
                .requestedAt(LocalDateTime.now().minusDays(2))
                .approvedAt(LocalDateTime.now().minusDays(1))
                .adminRemarks("Concession approved.")
                .build();

        FeeConcession rejected = FeeConcession.builder()
                .concessionId(2L)
                .fee(fee)
                .amount(new BigDecimal("10000.00"))
                .reason("Extra waiver")
                .status(FeeConcessionStatus.REJECTED)
                .requestedAt(LocalDateTime.now().minusDays(3))
                .adminRemarks("Supporting documents missing.")
                .build();

        when(concessionRepository.findByFee_Student_User_EmailOrderByRequestedAtDesc(
                "student@campussync.edu"))
                .thenReturn(List.of(approved, rejected));

        List<FeeConcessionResponseDTO> result =
                service.getMyRequests("student@campussync.edu");

        assertEquals(2, result.size());
        assertEquals(FeeConcessionStatus.APPROVED, result.get(0).getStatus());
        assertEquals("Concession approved.", result.get(0).getAdminRemarks());
        assertEquals(FeeConcessionStatus.REJECTED, result.get(1).getStatus());
        verify(concessionRepository)
                .findByFee_Student_User_EmailOrderByRequestedAtDesc("student@campussync.edu");
    }

    @Test
    void getRequestsByStudent_returnsStudentConcessionsForLinkedParentFlow() {
        FeeConcession pending = FeeConcession.builder()
                .concessionId(3L)
                .fee(fee)
                .amount(new BigDecimal("10000.00"))
                .reason("Financial hardship")
                .status(FeeConcessionStatus.PENDING)
                .requestedAt(LocalDateTime.now())
                .build();

        when(concessionRepository.findByFee_StudentOrderByRequestedAtDesc(student))
                .thenReturn(List.of(pending));

        List<FeeConcessionResponseDTO> result = service.getRequestsByStudent(student);

        assertEquals(1, result.size());
        assertEquals(FeeConcessionStatus.PENDING, result.get(0).getStatus());
        assertEquals(10L, result.get(0).getStudentId());
    }
}
