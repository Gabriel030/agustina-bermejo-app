package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CohortRetentionRepository;
import com.red_escuela.backend.enrollment.repository.CohortRetentionRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class CohortRetentionReader {

    private static final List<String> ACTIVE_STATUSES = List.of(
            EnrollmentStatus.ENROLLED.name(), EnrollmentStatus.IN_PROGRESS.name(), EnrollmentStatus.REGULAR.name(),
            EnrollmentStatus.APPROVAL_PENDING.name(), EnrollmentStatus.APPROVED.name(), EnrollmentStatus.FAILED.name());

    private final CohortRetentionRepository cohortRetentionRepository;

    public CohortRetentionReader(CohortRetentionRepository cohortRetentionRepository) {
        this.cohortRetentionRepository = cohortRetentionRepository;
    }

    public List<CohortRetentionRowView> readCohortRetention(Long programId, LocalDateTime now) {
        return cohortRetentionRepository.findCohortRetention(now, ACTIVE_STATUSES, programId).stream()
                .map(CohortRetentionReader::toView)
                .toList();
    }

    private static long valueOrZero(Long value) {
        return value == null ? 0 : value;
    }

    private static CohortRetentionRowView toView(CohortRetentionRow row) {
        return new CohortRetentionRowView(row.getCohortId(), row.getCohortCode(), row.getProgramId(), row.getProgramName(),
                row.getEnrolled(), row.getActive(), row.getGraduated(), row.getDroppedOut(), row.getOtherWithdrawn(),
                row.getAverageMonthsToGraduation(), row.getMedianMonthsToGraduation(), row.getP25MonthsToGraduation(),
                row.getP75MonthsToGraduation(), row.getPlannedYears(),
                valueOrZero(row.getStartedCoursework()), valueOrZero(row.getReachedHalfway()), Boolean.TRUE.equals(row.getIncludesImportedData()));
    }
}
