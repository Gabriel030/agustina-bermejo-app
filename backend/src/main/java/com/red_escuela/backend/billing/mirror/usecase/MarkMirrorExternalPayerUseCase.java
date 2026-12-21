package com.red_escuela.backend.billing.mirror.usecase;

import com.red_escuela.backend.billing.mirror.dto.MarkMirrorExternalPayerRequest;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerMarkResponse;

public interface MarkMirrorExternalPayerUseCase {
    MirrorExternalPayerMarkResponse markMirrorExternalPayer(Long studentId, MarkMirrorExternalPayerRequest request);
}
