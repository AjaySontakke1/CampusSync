package com.campussync.controller;

import com.campussync.dto.request.ExamMarksEntryRequestDTO;
import com.campussync.dto.response.ExamMarksEntryResponseDTO;
import com.campussync.dto.response.ExamStudentResponseDTO;
import com.campussync.dto.response.TeacherExamResponseDTO;
import com.campussync.service.TeacherExamResultService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teacher/exam-results")
@RequiredArgsConstructor
public class TeacherExamResultController {

    private final TeacherExamResultService teacherExamResultService;

    @GetMapping("/exams")
    @PreAuthorize("hasAuthority('EXAM_RESULT_ENTRY_VIEW')")
    public ResponseEntity<List<TeacherExamResponseDTO>> getAssignedExams(
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherExamResultService.getAssignedExams(authentication.getName())
        );
    }

    @GetMapping("/exams/{examId}/students")
    @PreAuthorize("hasAuthority('EXAM_RESULT_ENTRY_VIEW')")
    public ResponseEntity<List<ExamStudentResponseDTO>> getEligibleStudents(
            @PathVariable Long examId,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherExamResultService.getEligibleStudents(
                        examId,
                        authentication.getName()
                )
        );
    }

    @GetMapping("/exams/{examId}/results")
    @PreAuthorize("hasAuthority('EXAM_RESULT_ENTRY_VIEW')")
    public ResponseEntity<List<ExamMarksEntryResponseDTO>> getExamResults(
            @PathVariable Long examId,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherExamResultService.getExamResults(
                        examId,
                        authentication.getName()
                )
        );
    }

    @PostMapping("/exams/{examId}/marks")
    @PreAuthorize("hasAuthority('EXAM_RESULT_ENTRY_CREATE')")
    public ResponseEntity<ExamMarksEntryResponseDTO> enterMarks(
            @PathVariable Long examId,
            @Valid @RequestBody ExamMarksEntryRequestDTO request,
            Authentication authentication) {

        ExamMarksEntryResponseDTO response = teacherExamResultService.enterMarks(
                examId,
                request,
                authentication.getName()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{resultId}")
    @PreAuthorize("hasAuthority('EXAM_RESULT_ENTRY_UPDATE')")
    public ResponseEntity<ExamMarksEntryResponseDTO> updateDraftMarks(
            @PathVariable Long resultId,
            @Valid @RequestBody ExamMarksEntryRequestDTO request,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherExamResultService.updateDraftMarks(
                        resultId,
                        request,
                        authentication.getName()
                )
        );
    }

    @PutMapping("/exams/{examId}/submit")
    @PreAuthorize("hasAuthority('EXAM_RESULT_ENTRY_SUBMIT')")
    public ResponseEntity<List<ExamMarksEntryResponseDTO>> submitExamResults(
            @PathVariable Long examId,
            Authentication authentication) {

        return ResponseEntity.ok(
                teacherExamResultService.submitExamResults(
                        examId,
                        authentication.getName()
                )
        );
    }
}
