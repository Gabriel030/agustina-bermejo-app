package com.red_escuela.backend.billing.mirror.usecase;

import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerMarkResponse;
import com.red_escuela.backend.billing.mirror.dto.UnmarkMirrorExternalPayerRequest;

public interface UnmarkMirrorExternalPayerUseCase {
    MirrorExternalPayerMarkResponse unmarkMirrorExternalPayer(Long studentId, Long markId, UnmarkMirrorExternalPayerRequest request);
}
