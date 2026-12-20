package com.red_escuela.backend.billing.run.domain;

import java.util.List;

public record MonthlyRunCancellationPreviewResult(MonthlyRunCancellationPreview preview, List<MonthlyRunCancellationLine> lines) {

    public MonthlyRunCancellationPreviewResult {
        lines = List.copyOf(lines);
    }
}
