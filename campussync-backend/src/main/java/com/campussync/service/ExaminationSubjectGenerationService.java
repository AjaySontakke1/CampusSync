package com.campussync.service;

import com.campussync.dto.response.ExaminationSubjectPreviewDTO;
import com.campussync.entity.*;
import com.campussync.enums.ExaminationSubjectCategory;
import com.campussync.enums.ResultStatus;
import com.campussync.repository.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ExaminationSubjectGenerationService {

    private final CourseEnrollmentRepository enrollmentRepository;
    private final ExamResultRepository examResultRepository;
    private final SemesterOfferingRepository semesterOfferingRepository;
    private final SemesterSubjectAssignmentRepository semesterSubjectAssignmentRepository;
    private final ExaminationFormSubjectRepository formSubjectRepository;

    public static final Comparator<ExamResult> LATEST_RESULT_COMPARATOR =
            Comparator.comparing(
                    (ExamResult result) ->
                            result.getExam().getExamDate(),
                    Comparator.nullsFirst(Comparator.naturalOrder())
            )
            .thenComparing(
                    ExamResult::getPublishedAt,
                    Comparator.nullsFirst(Comparator.naturalOrder())
            )
            .thenComparing(
                    ExamResult::getResultId,
                    Comparator.nullsFirst(Comparator.naturalOrder())
            );

    private record SubjectSelection(
            Subject subject,
            ExaminationSubjectCategory category
    ) {}

    @Transactional(readOnly = true)
    public List<ExaminationSubjectPreviewDTO> previewSubjects(
            ExaminationSession session,
            Student student) {

        return buildSubjectSelections(session, student)
                .stream()
                .map(selection -> ExaminationSubjectPreviewDTO.builder()
                        .subjectId(selection.subject().getSubjectId())
                        .subjectName(selection.subject().getSubjectName())
                        .subjectCode(selection.subject().getSubjectCode())
                        .originalSemesterId(
                                selection.subject().getSemester().getSemesterId()
                        )
                        .originalSemesterName(
                                selection.subject().getSemester().getSemesterName()
                        )
                        .subjectCategory(selection.category())
                        .build())
                .toList();
    }

    @Transactional
    public void generateSubjects(ExaminationForm form, Student student) {

        List<SubjectSelection> selections =
                buildSubjectSelections(form.getExaminationSession(), student);

        for (SubjectSelection selection : selections) {
            saveFormSubject(
                    form,
                    selection.subject(),
                    selection.category()
            );
        }
    }

    private List<SubjectSelection> buildSubjectSelections(
            ExaminationSession session,
            Student student) {

        // 1. Find the matching active enrollment.
        List<CourseEnrollment> matchingEnrollments =
                enrollmentRepository.findAllByStudentAndActiveTrue(student)
                        .stream()
                        .filter(enrollment ->
                                Objects.equals(
                                        enrollment.getSemester().getSemesterId(),
                                        session.getSemester().getSemesterId()
                                )
                                &&
                                Objects.equals(
                                        enrollment.getAcademicYear().getAcademicYearId(),
                                        session.getAcademicYear().getAcademicYearId()
                                )
                        )
                        .toList();

        if (matchingEnrollments.isEmpty()) {
            throw new IllegalStateException(
                    "No active enrollment found for this examination session"
            );
        }

        if (matchingEnrollments.size() > 1) {
            throw new IllegalStateException(
                    "Multiple active enrollments found for this examination session"
            );
        }

        CourseEnrollment enrollment = matchingEnrollments.get(0);

        // 2. Find and validate the semester offering.
        SemesterOffering offering = enrollment.getSemesterOffering();

        if (offering == null) {
            offering = semesterOfferingRepository
                    .findBySemesterAndAcademicYear(
                            enrollment.getSemester(),
                            enrollment.getAcademicYear()
                    )
                    .orElseThrow(() -> new IllegalStateException(
                            "Semester offering is not assigned to the student's enrollment"
                    ));
        }

        if (!Objects.equals(
                offering.getSemester().getSemesterId(),
                enrollment.getSemester().getSemesterId()
        ) || !Objects.equals(
                offering.getAcademicYear().getAcademicYearId(),
                enrollment.getAcademicYear().getAcademicYearId()
        )) {
            throw new IllegalStateException(
                    "Student enrollment and semester offering do not match"
            );
        }

        // 3. Collect regular subjects.
        Map<Long, SubjectSelection> selections = new LinkedHashMap<>();

        List<SemesterSubjectAssignment> assignments =
                semesterSubjectAssignmentRepository
                        .findBySemesterOfferingAndActiveTrue(offering);

        for (SemesterSubjectAssignment assignment : assignments) {

            Subject subject = assignment.getSubject();

            if (!subject.isActive()) {
                continue;
            }

            selections.putIfAbsent(
                    subject.getSubjectId(),
                    new SubjectSelection(
                            subject,
                            ExaminationSubjectCategory.REGULAR
                    )
            );
        }

        // 4. Retrieve published results only.
        List<ExamResult> publishedResults =
                examResultRepository.findByStudentAndPublishedTrue(student);

        // 5. Identify the latest published result per previous-semester subject
        //    within the student's course (regardless of division or academic year).
        Map<Long, ExamResult> latestResultBySubject = new HashMap<>();

        for (ExamResult result : publishedResults) {

            Exam exam = result.getExam();

            if (!Objects.equals(
                    exam.getCourse().getCourseId(),
                    enrollment.getCourse().getCourseId()
            )) {
                continue;
            }

            Subject examSubject = exam.getSubject();

            if (!examSubject.isActive()) {
                continue;
            }

            if (examSubject.getSemester().getSemesterNumber()
                    >= session.getSemester().getSemesterNumber()) {
                continue;
            }

            Long subjectId = examSubject.getSubjectId();

            ExamResult existing = latestResultBySubject.get(subjectId);

            if (existing == null ||
                    LATEST_RESULT_COMPARATOR.compare(result, existing) > 0) {

                latestResultBySubject.put(subjectId, result);
            }
        }

        // 6. Add failed or absent subjects as backlog.
        for (Map.Entry<Long, ExamResult> entry :
                latestResultBySubject.entrySet()) {

            Long subjectId = entry.getKey();
            ExamResult latestResult = entry.getValue();

            if (selections.containsKey(subjectId)) {
                continue;
            }

            if (latestResult.getStatus() == ResultStatus.FAIL ||
                    latestResult.getStatus() == ResultStatus.ABSENT) {

                selections.put(
                        subjectId,
                        new SubjectSelection(
                                latestResult.getExam().getSubject(),
                                ExaminationSubjectCategory.BACKLOG
                        )
                );
            }
        }

        return new ArrayList<>(selections.values());
    }

    private void saveFormSubject(
            ExaminationForm form,
            Subject subject,
            ExaminationSubjectCategory category) {

        boolean alreadyExists =
                formSubjectRepository
                        .existsByExaminationFormAndSubjectSubjectId(
                                form,
                                subject.getSubjectId()
                        );

        if (alreadyExists) {
            return;
        }

        ExaminationFormSubject formSubject =
                ExaminationFormSubject.builder()
                        .examinationForm(form)
                        .subject(subject)
                        .originalSemester(subject.getSemester())
                        .subjectCategory(category)
                        .build();

        formSubjectRepository.save(formSubject);
    }
}
