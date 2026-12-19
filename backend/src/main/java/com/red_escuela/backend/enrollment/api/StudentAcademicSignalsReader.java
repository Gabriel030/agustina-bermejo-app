package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.StudentAcademicSignalsRepository;
import com.red_escuela.backend.enrollment.repository.StudentAcademicSignalsRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class StudentAcademicSignalsReader {

    public static final int INACTIVITY_WINDOW_DAYS = 30;

    private static final List<String> PERIOD_STATUSES = List.of(
            EnrollmentStatus.ENROLLED.name(), EnrollmentStatus.IN_PROGRESS.name(), EnrollmentStatus.REGULAR.name(),
            EnrollmentStatus.APPROVAL_PENDING.name(), EnrollmentStatus.APPROVED.name(), EnrollmentStatus.FAILED.name());

    private static final List<String> ATTENDING_STATUSES = EnrollmentStatus.attending().stream().map(Enum::name).toList();

    private final StudentAcademicSignalsRepository studentAcademicSignalsRepository;

    public StudentAcademicSignalsReader(StudentAcademicSignalsRepository studentAcademicSignalsRepository) {
        this.studentAcademicSignalsRepository = studentAcademicSignalsRepository;
    }

    public Long resolveTermId(Long termId, LocalDateTime now) {
        return termId != null ? termId : studentAcademicSignalsRepository.findLatestStartedTermId(now);
    }

    public List<StudentAcademicSignalsView> readSignals(Long programId, Long termId, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        LocalDate windowStart = today.minusDays(INACTIVITY_WINDOW_DAYS);
        return studentAcademicSignalsRepository.findStudentAcademicSignals(termId, programId, now, today, windowStart,
                        windowStart.atStartOfDay(), PERIOD_STATUSES, ATTENDING_STATUSES).stream()
                .map(StudentAcademicSignalsReader::toView)
                .toList();
    }

    private static StudentAcademicSignalsView toView(StudentAcademicSignalsRow row) {
        return new StudentAcademicSignalsView(row.getStudentId(), row.getFirstName(), row.getLastName(), row.getDocumentNumber(),
                row.getProgramId(), row.getProgramName(), row.getFailedSubjects() == null ? 0 : row.getFailedSubjects(),
                Boolean.TRUE.equals(row.getNoActivity()), Boolean.TRUE.equals(row.getImported()));
    }
}
