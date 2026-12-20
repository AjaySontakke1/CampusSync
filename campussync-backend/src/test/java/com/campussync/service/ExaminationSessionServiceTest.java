package com.campussync.service;

import com.campussync.entity.AcademicYear;
import com.campussync.entity.ExaminationSession;
import com.campussync.entity.ExaminationSessionExtension;
import com.campussync.entity.Semester;
import com.campussync.entity.User;
import com.campussync.enums.ExamSessionStatus;
import com.campussync.enums.RegistrationPhase;
import com.campussync.enums.Role;
import com.campussync.repository.AcademicYearRepository;
import com.campussync.repository.ExaminationSessionExtensionRepository;
import com.campussync.repository.ExaminationSessionRepository;
import com.campussync.repository.SemesterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExaminationSessionServiceTest {

    @Mock
    private ExaminationSessionRepository sessionRepository;

    @Mock
    private SemesterRepository semesterRepository;

    @Mock
    private AcademicYearRepository academicYearRepository;

    @Mock
    private ExaminationSessionExtensionRepository extensionRepository;

    @InjectMocks
    private ExaminationSessionService sessionService;

    private LocalDate today;
    private AcademicYear academicYear;
    private Semester semester;
    private ExaminationSession openSession;
    private User adminUser;
    private User studentUser;

    @BeforeEach
    void setUp() {
        today = LocalDate.now();

        academicYear = AcademicYear.builder()
                .academicYearId(1L)
                .name("2026-2027")
                .startDate(today.minusMonths(2))
                .endDate(today.plusMonths(6))
                .active(true)
                .build();

        semester = Semester.builder()
                .semesterId(1L)
                .semesterNumber(1)
                .semesterName("Semester 1")
                .active(true)
                .build();

        openSession = ExaminationSession.builder()
                .examinationSessionId(10L)
                .examinationName("End Term Exam")
                .semester(semester)
                .academicYear(academicYear)
                .formStartDate(today.minusDays(5))
                .formEndDate(today.plusDays(3))
                .lateStartDate(today.plusDays(4))
                .lateEndDate(today.plusDays(8))
                .lateFee(new BigDecimal("500.00"))
                .status(ExamSessionStatus.OPEN)
                .build();

        adminUser = User.builder()
                .id(1L)
                .username("admin")
                .email("admin@campussync.edu")
                .firstName("Exam")
                .lastName("Admin")
                .role(Role.ADMIN)
                .active(true)
                .build();

        studentUser = User.builder()
                .id(2L)
                .username("student")
                .email("student@campussync.edu")
                .firstName("Test")
                .lastName("Student")
                .role(Role.STUDENT)
                .active(true)
                .build();
    }

    @Test
    void extendRegistration_adminBeforeDeadline_clearsLateFeeAndSavesExtension() {
        LocalDate previousEnd = openSession.getFormEndDate();
        LocalDate extendedEnd = today.plusDays(10);

        when(sessionRepository.findById(10L)).thenReturn(Optional.of(openSession));
        when(extensionRepository.save(any(ExaminationSessionExtension.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(sessionRepository.save(any(ExaminationSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExaminationSessionExtension saved = sessionService.extendRegistration(
                10L,
                extendedEnd,
                "Portal maintenance downtime",
                adminUser
        );

        assertEquals(previousEnd, saved.getPreviousEndDate());
        assertEquals(extendedEnd, saved.getNewEndDate());
        assertEquals("Portal maintenance downtime", saved.getReason());
        assertEquals(adminUser, saved.getExtendedBy());

        assertEquals(extendedEnd, openSession.getFormEndDate());
        assertNull(openSession.getLateStartDate());
        assertNull(openSession.getLateEndDate());
        assertEquals(0, BigDecimal.ZERO.compareTo(openSession.getLateFee()));

        verify(extensionRepository).save(any(ExaminationSessionExtension.class));
        verify(sessionRepository).save(openSession);
    }

    @Test
    void extendRegistration_studentAttempt_throwsAccessDenied() {
        assertThrows(AccessDeniedException.class, () ->
                sessionService.extendRegistration(
                        10L,
                        today.plusDays(10),
                        "Unauthorized attempt",
                        studentUser
                )
        );

        verifyNoInteractions(sessionRepository, extensionRepository);
    }

    @Test
    void extendRegistration_afterDeadline_throwsIllegalState() {
        openSession.setFormEndDate(today.minusDays(1));
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(openSession));

        assertThrows(IllegalStateException.class, () ->
                sessionService.extendRegistration(
                        10L,
                        today.plusDays(5),
                        "Late extension attempt",
                        adminUser
                )
        );

        verifyNoInteractions(extensionRepository);
    }

    @Test
    void extendRegistration_newDeadlineNotAfterCurrent_throwsIllegalArgument() {
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(openSession));

        assertThrows(IllegalArgumentException.class, () ->
                sessionService.extendRegistration(
                        10L,
                        openSession.getFormEndDate(),
                        "Same date should fail",
                        adminUser
                )
        );

        assertThrows(IllegalArgumentException.class, () ->
                sessionService.extendRegistration(
                        10L,
                        openSession.getFormEndDate().minusDays(1),
                        "Earlier date should fail",
                        adminUser
                )
        );

        verifyNoInteractions(extensionRepository);
    }

    @Test
    void extendRegistration_exceedsAcademicYear_throwsIllegalArgument() {
        when(sessionRepository.findById(10L)).thenReturn(Optional.of(openSession));

        LocalDate beyondYear = academicYear.getEndDate().plusDays(1);

        assertThrows(IllegalArgumentException.class, () ->
                sessionService.extendRegistration(
                        10L,
                        beyondYear,
                        "Exceeds academic year",
                        adminUser
                )
        );

        verifyNoInteractions(extensionRepository);
    }

    @Test
    void extendRegistration_multipleExtensions_preservesAllHistoryRecords() {
        LocalDate initialEnd = openSession.getFormEndDate();
        LocalDate firstExtendedEnd = today.plusDays(7);
        LocalDate secondExtendedEnd = today.plusDays(12);

        when(sessionRepository.findById(10L)).thenReturn(Optional.of(openSession));
        when(extensionRepository.save(any(ExaminationSessionExtension.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(sessionRepository.save(any(ExaminationSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExaminationSessionExtension first = sessionService.extendRegistration(
                10L, firstExtendedEnd, "First extension", adminUser);
        ExaminationSessionExtension second = sessionService.extendRegistration(
                10L, secondExtendedEnd, "Second extension", adminUser);

        assertEquals(initialEnd, first.getPreviousEndDate());
        assertEquals(firstExtendedEnd, first.getNewEndDate());
        assertEquals(firstExtendedEnd, second.getPreviousEndDate());
        assertEquals(secondExtendedEnd, second.getNewEndDate());
        assertEquals(secondExtendedEnd, openSession.getFormEndDate());

        when(extensionRepository.findByExaminationSessionOrderByExtendedAtAsc(openSession))
                .thenReturn(List.of(first, second));

        List<ExaminationSessionExtension> history = sessionService.getExtensionHistory(10L);
        assertEquals(2, history.size());
        assertEquals(firstExtendedEnd, history.get(0).getNewEndDate());
        assertEquals(secondExtendedEnd, history.get(1).getNewEndDate());

        verify(extensionRepository, times(2)).save(any(ExaminationSessionExtension.class));
    }

    @Test
    void determineRegistrationPhase_duringExtension_returnsExtended() {
        ExaminationSessionExtension activeExtension = ExaminationSessionExtension.builder()
                .extensionId(100L)
                .examinationSession(openSession)
                .previousEndDate(today.minusDays(1))
                .newEndDate(today.plusDays(5))
                .reason("Extended window")
                .extendedBy(adminUser)
                .build();

        openSession.setFormEndDate(today.plusDays(5));

        when(extensionRepository.findByExaminationSessionOrderByExtendedAtAsc(openSession))
                .thenReturn(List.of(activeExtension));

        assertEquals(
                RegistrationPhase.EXTENDED,
                sessionService.determineRegistrationPhase(openSession)
        );
    }

    @Test
    void determineRegistrationPhase_regularAndLatePeriods_returnExpectedPhases() {
        when(extensionRepository.findByExaminationSessionOrderByExtendedAtAsc(openSession))
                .thenReturn(List.of());

        assertEquals(
                RegistrationPhase.REGULAR,
                sessionService.determineRegistrationPhase(openSession)
        );

        openSession.setFormStartDate(today.minusDays(10));
        openSession.setFormEndDate(today.minusDays(5));
        openSession.setLateStartDate(today.minusDays(4));
        openSession.setLateEndDate(today.plusDays(2));

        assertEquals(
                RegistrationPhase.LATE,
                sessionService.determineRegistrationPhase(openSession)
        );
    }
}
