package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.FinalExamCandidateRow;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Component
@Transactional(readOnly = true)
public class FinalExamCandidateFinder {

    private static final List<ProgramEnrollmentStatus> ACTIVE_PROGRAM_STATUSES =
            List.of(ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED);

    private final SubjectSectionEnrollmentRepository programEnrollmentRepository;
    private final CourseSubjectSectionEnrollmentRepository courseEnrollmentRepository;

    public FinalExamCandidateFinder(SubjectSectionEnrollmentRepository programEnrollmentRepository,
                                    CourseSubjectSectionEnrollmentRepository courseEnrollmentRepository) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.courseEnrollmentRepository = courseEnrollmentRepository;
    }

    public List<FinalExamCandidateView> findProgramCandidates(Long subjectId, String query) {
        List<FinalExamCandidateRow> rows = programEnrollmentRepository.findFinalExamCandidates(
                subjectId, EnrollmentStatus.REGULAR, ACTIVE_PROGRAM_STATUSES, likePattern(query));
        return rows.stream().map(this::viewOf).toList();
    }

    public List<FinalExamCandidateView> findCourseCandidates(Long courseSubjectId, String query) {
        List<FinalExamCandidateRow> rows = courseEnrollmentRepository.findFinalExamCandidates(
                courseSubjectId, EnrollmentStatus.REGULAR, likePattern(query));
        return rows.stream().map(this::viewOf).toList();
    }

    private FinalExamCandidateView viewOf(FinalExamCandidateRow row) {
        return new FinalExamCandidateView(row.getEnrollmentId(), row.getPersonId(), row.getName(),
                row.getLastname(), row.getDni(), row.getTitleName());
    }

    private String likePattern(String query) {
        String escaped = query.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
