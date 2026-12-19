package com.red_escuela.backend.billing.mirror.dto;

import java.util.List;

public record MirrorExternalPayerOverviewResponse(boolean markingAvailable, List<MirrorExternalPayerMarkResponse> marks) {
}
