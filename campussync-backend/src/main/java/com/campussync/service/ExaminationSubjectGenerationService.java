package com.campussync.service;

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

    @Transactional
    public void generateSubjects(ExaminationForm form, Student student) {

        ExaminationSession session = form.getExaminationSession();

        // 1. Find the student's enrollment matching this examination session.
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

        // 2. Validate the student's semester offering.
        SemesterOffering offering = enrollment.getSemesterOffering();
        if (offering == null) {
            offering = semesterOfferingRepository
                    .findBySemesterAndAcademicYear(
                            enrollment.getSemester(),
                            enrollment.getAcademicYear()
                    )
                    .orElse(null);
        }

        if (offering == null) {
            throw new IllegalStateException(
                    "Semester offering is not assigned to the student's enrollment"
            );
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

        // 3. Generate regular subjects from the actual offering.
        Set<Long> regularSubjectIds = new HashSet<>();

        List<SemesterSubjectAssignment> assignments =
                semesterSubjectAssignmentRepository
                        .findBySemesterOfferingAndActiveTrue(offering);

        for (SemesterSubjectAssignment assignment : assignments) {

            Subject subject = assignment.getSubject();

            if (!subject.isActive()) {
                continue;
            }

            if (!regularSubjectIds.add(subject.getSubjectId())) {
                continue;
            }

            saveFormSubject(
                    form,
                    subject,
                    ExaminationSubjectCategory.REGULAR
            );
        }

        // 4. Retrieve only officially published results.
        List<ExamResult> publishedResults =
                examResultRepository.findByStudentAndPublishedTrue(student);

        // 5. Find the latest published result for each subject.
        Map<Long, ExamResult> latestResultBySubject = new HashMap<>();

        Comparator<ExamResult> resultComparator =
                Comparator.comparing(
                        (ExamResult result) ->
                                result.getExam().getExamDate()
                )
                .thenComparing(
                        ExamResult::getPublishedAt,
                        Comparator.nullsFirst(Comparator.naturalOrder())
                )
                .thenComparing(
                        ExamResult::getResultId,
                        Comparator.nullsFirst(Comparator.naturalOrder())
                );

        for (ExamResult result : publishedResults) {

            Exam exam = result.getExam();

            // Results must belong to the student's course and division.
            if (!Objects.equals(
                    exam.getCourse().getCourseId(),
                    enrollment.getCourse().getCourseId()
            )) {
                continue;
            }

            if (!Objects.equals(
                    exam.getDivision(),
                    enrollment.getDivision()
            )) {
                continue;
            }

            Subject subject = exam.getSubject();
            Long subjectId = subject.getSubjectId();

            ExamResult existing =
                    latestResultBySubject.get(subjectId);

            if (existing == null ||
                    resultComparator.compare(result, existing) > 0) {

                latestResultBySubject.put(subjectId, result);
            }
        }

        // 6. Add failed or absent subjects as backlog.
        for (Map.Entry<Long, ExamResult> entry :
                latestResultBySubject.entrySet()) {

            Long subjectId = entry.getKey();
            ExamResult latestResult = entry.getValue();

            // Do not add a regular subject again as backlog.
            if (regularSubjectIds.contains(subjectId)) {
                continue;
            }

            if (latestResult.getStatus() == ResultStatus.FAIL ||
                    latestResult.getStatus() == ResultStatus.ABSENT) {

                saveFormSubject(
                        form,
                        latestResult.getExam().getSubject(),
                        ExaminationSubjectCategory.BACKLOG
                );
            }
        }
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
