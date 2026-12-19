package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.CohortRetentionItemResponse;
import com.red_escuela.backend.analytics.dto.CohortRetentionResponse;
import com.red_escuela.backend.enrollment.api.CohortRetentionReader;
import com.red_escuela.backend.enrollment.api.CohortRetentionRowView;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class CohortRetentionLister {

    static final long MINIMUM_ENROLLED_FOR_RATES = 10;

    private final CohortRetentionReader cohortRetentionReader;
    private final Clock clock;

    public CohortRetentionLister(CohortRetentionReader cohortRetentionReader, Clock clock) {
        this.cohortRetentionReader = cohortRetentionReader;
        this.clock = clock;
    }

    public CohortRetentionResponse list(Long programId) {
        return new CohortRetentionResponse(cohortRetentionReader.readCohortRetention(programId, LocalDateTime.now(clock)).stream()
                .map(CohortRetentionLister::toItem)
                .toList());
    }

    private static CohortRetentionItemResponse toItem(CohortRetentionRowView row) {
        return new CohortRetentionItemResponse(row.cohortId(), row.cohortCode(), row.programId(), row.programName(), row.enrolled(),
                row.active(), row.graduated(), row.droppedOut(), row.otherWithdrawn(), retentionPercent(row),
                row.averageMonthsToGraduation(), row.medianMonthsToGraduation(), row.p25MonthsToGraduation(),
                row.p75MonthsToGraduation(), row.plannedYears(), row.startedCoursework(), row.reachedHalfway(), row.includesImportedData(), row.enrolled() < MINIMUM_ENROLLED_FOR_RATES);
    }

    private static Percentage retentionPercent(CohortRetentionRowView row) {
        return Percentage.ratio(row.enrolled() - row.droppedOut(), row.enrolled()).orElse(null);
    }
}
