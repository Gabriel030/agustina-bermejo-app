package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.StudentEnrollmentRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class StudentEnrollmentSummaryReader {

    private static final String PROGRAM = "PROGRAM";
    private static final String COURSE = "COURSE";

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;

    public StudentEnrollmentSummaryReader(ProgramEnrollmentRepository programEnrollmentRepository,
                                          CourseEnrollmentRepository courseEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.courseEnrollmentRepository = courseEnrollmentRepository;
    }

    public Map<Long, List<StudentEnrollmentSummary>> byStudent(Collection<Long> studentIds) {
        Map<Long, List<StudentEnrollmentSummary>> summaries = new HashMap<>();
        if (studentIds.isEmpty()) {
            return summaries;
        }
        collect(summaries, PROGRAM, programEnrollmentRepository.findSummaryRowsByStudentIds(studentIds));
        collect(summaries, COURSE, courseEnrollmentRepository.findSummaryRowsByStudentIds(studentIds));
        return summaries;
    }

    private static void collect(Map<Long, List<StudentEnrollmentSummary>> summaries, String kind, List<StudentEnrollmentRow> rows) {
        for (StudentEnrollmentRow row : rows) {
            summaries.computeIfAbsent(row.getStudentId(), id -> new ArrayList<>())
                    .add(new StudentEnrollmentSummary(kind, row.getName(), row.getStatus()));
        }
    }
}
