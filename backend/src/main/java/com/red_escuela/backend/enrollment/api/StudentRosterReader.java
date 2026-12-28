package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository.StatusMatrixStudentRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class StudentRosterReader {

    private static final List<ProgramEnrollmentStatus> STUDENT_STATUSES =
            List.of(ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED);

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final ActiveSectionEnrollmentFinder activeSectionEnrollmentFinder;

    public StudentRosterReader(ProgramEnrollmentRepository programEnrollmentRepository,
            ActiveSectionEnrollmentFinder activeSectionEnrollmentFinder) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.activeSectionEnrollmentFinder = activeSectionEnrollmentFinder;
    }

    public List<StudentRosterRowView> read(StudentRosterQuery query) {
        List<StatusMatrixStudentRow> students = programEnrollmentRepository
                .findStatusMatrixStudents(query.planId(), STUDENT_STATUSES).stream()
                .filter(student -> StatusMatrixStudentMatcher.matches(student, query.cohortId(), query.entryYear(), query.search()))
                .toList();
        List<Long> enrollmentIds = students.stream().map(StatusMatrixStudentRow::getEnrollmentId).toList();
        Map<Long, List<Long>> activeSections = activeSectionEnrollmentFinder
                .activeProgramSectionEnrollmentIdsByEnrollment(enrollmentIds);
        return students.stream()
                .map(student -> rowOf(student, activeSections.getOrDefault(student.getEnrollmentId(), List.of())))
                .sorted(byName())
                .toList();
    }

    private StudentRosterRowView rowOf(StatusMatrixStudentRow student, List<Long> activeSectionEnrollmentIds) {
        return new StudentRosterRowView(student.getEnrollmentId(), student.getStudentId(), student.getLastname(),
                student.getName(), student.getDocumentNumber(), student.getCohortCode(), student.getEntryYear(),
                student.getStatus() == ProgramEnrollmentStatus.PAUSED, activeSectionEnrollmentIds);
    }

    private Comparator<StudentRosterRowView> byName() {
        return Comparator
                .comparing((StudentRosterRowView row) -> StatusMatrixStudentMatcher.normalized(row.lastname()))
                .thenComparing(row -> StatusMatrixStudentMatcher.normalized(row.name()))
                .thenComparing(StudentRosterRowView::enrollmentId);
    }
}
