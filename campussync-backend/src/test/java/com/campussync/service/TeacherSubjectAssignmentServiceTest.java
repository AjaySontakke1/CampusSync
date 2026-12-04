package com.campussync.service;

import com.campussync.dto.response.TeacherSubjectAssignmentResponse;
import com.campussync.entity.AcademicYear;
import com.campussync.entity.Course;
import com.campussync.entity.Semester;
import com.campussync.entity.Subject;
import com.campussync.entity.Teacher;
import com.campussync.entity.TeacherSubjectAssignment;
import com.campussync.entity.User;
import com.campussync.repository.AcademicYearRepository;
import com.campussync.repository.CourseRepository;
import com.campussync.repository.SemesterRepository;
import com.campussync.repository.SubjectRepository;
import com.campussync.repository.TeacherRepository;
import com.campussync.repository.TeacherSubjectAssignmentRepository;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherSubjectAssignmentServiceTest {

    @Mock
    private TeacherRepository teacherRepository;

    @Mock
    private SubjectRepository subjectRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private SemesterRepository semesterRepository;

    @Mock
    private AcademicYearRepository academicYearRepository;

    @Mock
    private TeacherSubjectAssignmentRepository assignmentRepository;

    @Mock
    private TeacherSubjectAssignmentHistoryService historyService;

    @InjectMocks
    private TeacherSubjectAssignmentService service;

    @Test
    void getMyAssignments_returnsOnlyLoggedInTeachersAssignments() {
        User userA = User.builder()
                .email("teacherA@campussync.edu")
                .firstName("Alice")
                .lastName("Smith")
                .build();
        Teacher teacherA = Teacher.builder().teacherId(1L).user(userA).build();

        Subject subject = Subject.builder()
                .subjectId(10L)
                .subjectName("Data Structures")
                .subjectCode("CS201")
                .build();
        Course course = Course.builder().courseId(20L).courseName("B.Tech CS").build();
        Semester semester = Semester.builder().semesterId(30L).semesterName("Sem 3").build();
        AcademicYear academicYear = AcademicYear.builder().academicYearId(40L).name("2026-2027").build();

        TeacherSubjectAssignment assignmentA = TeacherSubjectAssignment.builder()
                .assignmentId(100L)
                .teacher(teacherA)
                .subject(subject)
                .course(course)
                .semester(semester)
                .academicYear(academicYear)
                .division("A")
                .active(true)
                .build();

        when(teacherRepository.findByUserEmail("teacherA@campussync.edu"))
                .thenReturn(Optional.of(teacherA));
        when(assignmentRepository.findByTeacher(teacherA))
                .thenReturn(List.of(assignmentA));

        List<TeacherSubjectAssignmentResponse> result =
                service.getMyAssignments("teacherA@campussync.edu");

        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getAssignmentId());
        assertEquals(1L, result.get(0).getTeacherId());
        assertEquals("Data Structures", result.get(0).getSubjectName());
        verify(teacherRepository).findByUserEmail("teacherA@campussync.edu");
        verify(assignmentRepository).findByTeacher(teacherA);
    }

    @Test
    void getMyAssignments_whenTeacherProfileMissing_throwsEntityNotFoundException() {
        when(teacherRepository.findByUserEmail("missing@campussync.edu"))
                .thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> service.getMyAssignments("missing@campussync.edu"));

        verifyNoInteractions(assignmentRepository);
    }
}
