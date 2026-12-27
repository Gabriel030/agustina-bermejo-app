package com.red_escuela.backend.billing.reporting.dto;

import com.red_escuela.backend.billing.reporting.domain.ForecastDeviation;
import com.red_escuela.backend.billing.reporting.domain.SavedForecastSnapshot;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.Percentage;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ForecastSnapshotResponse(Long id, LocalDate cutoffDate, LocalDateTime savedAt, String savedBy,
                                       @Schema(nullable = true) Long programId, @Schema(nullable = true) Long courseId, Assumptions assumptions,
                                       Money total, @Schema(nullable = true) Deviation deviation) {

    public static ForecastSnapshotResponse from(SavedForecastSnapshot snapshot) {
        Assumptions assumptions = new Assumptions(snapshot.assumptions().moraPercent(), snapshot.assumptions().dropPercent(),
                snapshot.assumptions().scheduledIncreases());
        Deviation deviation = snapshot.deviation().map(Deviation::from).orElse(null);
        return new ForecastSnapshotResponse(snapshot.id(), snapshot.cutoffDate(), snapshot.savedAt(), snapshot.savedBy(), snapshot.programId(),
                snapshot.courseId(), assumptions, snapshot.total(), deviation);
    }

    public record Assumptions(Percentage moraPercent, Percentage dropPercent, boolean scheduledIncreases) {
    }

    public record Deviation(int closedMonths, Money expected, Money collected, Money difference) {

        static Deviation from(ForecastDeviation deviation) {
            return new Deviation(deviation.closedMonths(), deviation.expected(), deviation.collected(), deviation.difference());
        }
    }
}
