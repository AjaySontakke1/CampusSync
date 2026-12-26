package com.campussync.service;

import com.campussync.dto.request.ExamResultCorrectionDTO;
import com.campussync.dto.response.ExamResultCorrectionHistoryResponseDTO;
import com.campussync.entity.Exam;
import com.campussync.entity.ExamResult;
import com.campussync.entity.ExamResultCorrectionHistory;
import com.campussync.entity.ExamResultCorrectionRequest;
import com.campussync.entity.Student;
import com.campussync.entity.Subject;
import com.campussync.entity.User;
import com.campussync.enums.ResultCorrectionRequestStatus;
import com.campussync.enums.ResultStatus;
import com.campussync.enums.ResultWorkflowStatus;
import com.campussync.enums.Role;
import com.campussync.repository.ExamResultCorrectionHistoryRepository;
import com.campussync.repository.ExamResultCorrectionRequestRepository;
import com.campussync.repository.ExamResultRepository;
import com.campussync.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamResultCorrectionRequestServiceTest {

    @Mock
    private ExamResultCorrectionRequestRepository correctionRequestRepository;

    @Mock
    private ExamResultCorrectionHistoryRepository historyRepository;

    @Mock
    private ExamResultRepository examResultRepository;

    @Mock
    private UserRepository userRepository;

    private TeacherExamResultService teacherExamResultService;
    private ExamResultCorrectionRequestService service;

    private User adminUser;
    private Student student;
    private ExamResult publishedResult;
    private ExamResultCorrectionRequest approvedRequest;

    @BeforeEach
    void setUp() {
        teacherExamResultService = new TeacherExamResultService(
                null, null, null, null, null, null
        );
        service = new ExamResultCorrectionRequestService(
                correctionRequestRepository,
                historyRepository,
                examResultRepository,
                userRepository,
                teacherExamResultService
        );

        adminUser = User.builder()
                .id(1L)
                .email("exam.officer@campussync.edu")
                .firstName("Exam")
                .lastName("Officer")
                .role(Role.ADMIN)
                .active(true)
                .build();

        User studentUser = User.builder()
                .id(2L)
                .email("student@campussync.edu")
                .firstName("Aarav")
                .lastName("Patel")
                .role(Role.STUDENT)
                .active(true)
                .build();

        student = Student.builder()
                .studentId(10L)
                .user(studentUser)
                .rollNumber("CS2026-01")
                .build();

        Subject subject = Subject.builder()
                .subjectId(5L)
                .subjectName("Database Management")
                .build();

        Exam exam = Exam.builder()
                .examId(20L)
                .title("End Semester Exam")
                .subject(subject)
                .maxMarks(100)
                .build();

        publishedResult = ExamResult.builder()
                .resultId(25L)
                .exam(exam)
                .student(student)
                .marksObtained(65)
                .maxMarks(100)
                .grade("B")
                .status(ResultStatus.PASS)
                .published(true)
                .workflowStatus(ResultWorkflowStatus.PUBLISHED)
                .build();

        approvedRequest = ExamResultCorrectionRequest.builder()
                .requestId(12L)
                .requestNumber("RCR-10000001")
                .examResult(publishedResult)
                .student(student)
                .description("Re-evaluation requested")
                .physicalApplicationNumber("APP-2026-015")
                .receivedDate(LocalDate.now())
                .registeredBy(adminUser)
                .status(ResultCorrectionRequestStatus.APPROVED)
                .build();
    }

    @Test
    void correctPublishedResult_approvedRequest_updatesResultAndSavesHistory() {
        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(75);
        dto.setCorrectionReason("Verified against the original assessment record.");

        when(userRepository.findByEmail(adminUser.getEmail())).thenReturn(Optional.of(adminUser));
        when(correctionRequestRepository.findById(12L)).thenReturn(Optional.of(approvedRequest));
        when(historyRepository.save(any(ExamResultCorrectionHistory.class)))
                .thenAnswer(invocation -> {
                    ExamResultCorrectionHistory saved = invocation.getArgument(0);
                    saved.setHistoryId(101L);
                    saved.setCorrectedAt(LocalDateTime.now());
                    return saved;
                });

        ExamResultCorrectionHistoryResponseDTO response =
                service.correctPublishedResult(12L, dto, adminUser.getEmail());

        assertEquals(101L, response.getHistoryId());
        assertEquals(65, response.getOldMarks());
        assertEquals(75, response.getNewMarks());
        assertEquals(100, response.getMaxMarks());
        assertEquals("B", response.getOldGrade());
        assertEquals("B+", response.getNewGrade());
        assertEquals("PASS", response.getOldStatus());
        assertEquals("PASS", response.getNewStatus());
        assertEquals("Exam Officer", response.getCorrectedBy());

        assertEquals(75, publishedResult.getMarksObtained());
        assertEquals("B+", publishedResult.getGrade());
        assertEquals(ResultStatus.PASS, publishedResult.getStatus());
        assertEquals(ResultCorrectionRequestStatus.CORRECTED, approvedRequest.getStatus());

        verify(historyRepository).save(any(ExamResultCorrectionHistory.class));
        verify(examResultRepository).save(publishedResult);
        verify(correctionRequestRepository).save(approvedRequest);
    }

    @Test
    void correctPublishedResult_secondApprovedRequest_createsSeparateHistoryRecord() {
        ExamResultCorrectionRequest secondApprovedRequest = ExamResultCorrectionRequest.builder()
                .requestId(13L)
                .requestNumber("RCR-10000002")
                .examResult(publishedResult)
                .student(student)
                .description("Second verification")
                .physicalApplicationNumber("APP-2026-016")
                .receivedDate(LocalDate.now())
                .registeredBy(adminUser)
                .status(ResultCorrectionRequestStatus.APPROVED)
                .build();

        when(userRepository.findByEmail(adminUser.getEmail())).thenReturn(Optional.of(adminUser));
        when(correctionRequestRepository.findById(12L)).thenReturn(Optional.of(approvedRequest));
        when(correctionRequestRepository.findById(13L)).thenReturn(Optional.of(secondApprovedRequest));
        when(historyRepository.save(any(ExamResultCorrectionHistory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExamResultCorrectionDTO firstDto = new ExamResultCorrectionDTO();
        firstDto.setNewMarks(75);
        firstDto.setCorrectionReason("First verification");
        service.correctPublishedResult(12L, firstDto, adminUser.getEmail());

        ExamResultCorrectionDTO secondDto = new ExamResultCorrectionDTO();
        secondDto.setNewMarks(80);
        secondDto.setCorrectionReason("Second verification");
        service.correctPublishedResult(13L, secondDto, adminUser.getEmail());

        ArgumentCaptor<ExamResultCorrectionHistory> captor =
                ArgumentCaptor.forClass(ExamResultCorrectionHistory.class);
        verify(historyRepository, times(2)).save(captor.capture());

        List<ExamResultCorrectionHistory> savedHistories = captor.getAllValues();
        assertEquals(65, savedHistories.get(0).getOldMarks());
        assertEquals(75, savedHistories.get(0).getNewMarks());
        assertEquals(75, savedHistories.get(1).getOldMarks());
        assertEquals(80, savedHistories.get(1).getNewMarks());
        assertEquals("A", publishedResult.getGrade());
    }

    @Test
    void correctPublishedResult_pendingRequest_throwsIllegalState() {
        approvedRequest.setStatus(ResultCorrectionRequestStatus.PENDING);
        assertInvalidRequestStatusRejected();
    }

    @Test
    void correctPublishedResult_rejectedRequest_throwsIllegalState() {
        approvedRequest.setStatus(ResultCorrectionRequestStatus.REJECTED);
        assertInvalidRequestStatusRejected();
    }

    @Test
    void correctPublishedResult_alreadyCorrectedRequest_throwsIllegalState() {
        approvedRequest.setStatus(ResultCorrectionRequestStatus.CORRECTED);
        assertInvalidRequestStatusRejected();
    }

    @Test
    void correctPublishedResult_negativeMarks_throwsIllegalArgument() {
        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(-5);
        dto.setCorrectionReason("Invalid negative marks");

        when(userRepository.findByEmail(adminUser.getEmail())).thenReturn(Optional.of(adminUser));
        when(correctionRequestRepository.findById(12L)).thenReturn(Optional.of(approvedRequest));

        assertThrows(IllegalArgumentException.class,
                () -> service.correctPublishedResult(12L, dto, adminUser.getEmail()));

        verify(historyRepository, never()).save(any());
        verify(examResultRepository, never()).save(any());
    }

    @Test
    void correctPublishedResult_marksAboveMax_throwsIllegalArgument() {
        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(101);
        dto.setCorrectionReason("Marks above max");

        when(userRepository.findByEmail(adminUser.getEmail())).thenReturn(Optional.of(adminUser));
        when(correctionRequestRepository.findById(12L)).thenReturn(Optional.of(approvedRequest));

        assertThrows(IllegalArgumentException.class,
                () -> service.correctPublishedResult(12L, dto, adminUser.getEmail()));

        verify(historyRepository, never()).save(any());
        verify(examResultRepository, never()).save(any());
    }

    @Test
    void correctPublishedResult_unpublishedResult_throwsIllegalState() {
        publishedResult.setPublished(false);

        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(75);
        dto.setCorrectionReason("Correction attempt");

        when(userRepository.findByEmail(adminUser.getEmail())).thenReturn(Optional.of(adminUser));
        when(correctionRequestRepository.findById(12L)).thenReturn(Optional.of(approvedRequest));

        assertThrows(IllegalStateException.class,
                () -> service.correctPublishedResult(12L, dto, adminUser.getEmail()));

        verify(historyRepository, never()).save(any());
    }

    @Test
    void getCorrectionHistory_returnsMappedHistoryNewestFirst() {
        ExamResultCorrectionHistory h1 = ExamResultCorrectionHistory.builder()
                .historyId(2L)
                .examResult(publishedResult)
                .correctionRequest(approvedRequest)
                .oldMarks(75)
                .newMarks(80)
                .oldGrade("B+")
                .newGrade("A")
                .oldStatus("PASS")
                .newStatus("PASS")
                .correctionReason("Second correction")
                .correctedBy(adminUser)
                .correctedAt(LocalDateTime.now())
                .build();

        ExamResultCorrectionHistory h2 = ExamResultCorrectionHistory.builder()
                .historyId(1L)
                .examResult(publishedResult)
                .correctionRequest(approvedRequest)
                .oldMarks(65)
                .newMarks(75)
                .oldGrade("B")
                .newGrade("B+")
                .oldStatus("PASS")
                .newStatus("PASS")
                .correctionReason("First correction")
                .correctedBy(adminUser)
                .correctedAt(LocalDateTime.now().minusMinutes(5))
                .build();

        when(examResultRepository.findById(25L)).thenReturn(Optional.of(publishedResult));
        when(historyRepository.findByExamResultOrderByCorrectedAtDesc(publishedResult))
                .thenReturn(List.of(h1, h2));

        List<ExamResultCorrectionHistoryResponseDTO> history = service.getCorrectionHistory(25L);

        assertEquals(2, history.size());
        assertEquals(80, history.get(0).getNewMarks());
        assertEquals(65, history.get(1).getOldMarks());
    }

    private void assertInvalidRequestStatusRejected() {
        ExamResultCorrectionDTO dto = new ExamResultCorrectionDTO();
        dto.setNewMarks(75);
        dto.setCorrectionReason("Attempting correction");

        when(userRepository.findByEmail(adminUser.getEmail())).thenReturn(Optional.of(adminUser));
        when(correctionRequestRepository.findById(12L)).thenReturn(Optional.of(approvedRequest));

        assertThrows(IllegalStateException.class,
                () -> service.correctPublishedResult(12L, dto, adminUser.getEmail()));

        verify(historyRepository, never()).save(any());
        verify(examResultRepository, never()).save(any());
    }
}
