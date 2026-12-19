package com.red_escuela.backend.billing.mirror.usecase;

import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerOverviewResponse;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerStatusResponse;

public interface GetMirrorExternalPayerUseCase {
    MirrorExternalPayerOverviewResponse getMirrorExternalPayerOverview(Long studentId);

    MirrorExternalPayerStatusResponse getMirrorExternalPayerStatus(Long studentId);
}
