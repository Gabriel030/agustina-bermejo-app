package com.red_escuela.backend.billing.mirror.usecase;

import com.red_escuela.backend.billing.api.MirrorExternalPayerRecorder;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerMarkResponse;
import com.red_escuela.backend.billing.mirror.dto.UnmarkMirrorExternalPayerRequest;
import com.red_escuela.backend.billing.mirror.service.MirrorExternalPayerAssembler;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UnmarkMirrorExternalPayerService implements UnmarkMirrorExternalPayerUseCase {

    private final MirrorExternalPayerRecorder recorder;
    private final MirrorExternalPayerAssembler assembler;

    public UnmarkMirrorExternalPayerService(MirrorExternalPayerRecorder recorder, MirrorExternalPayerAssembler assembler) {
        this.recorder = recorder;
        this.assembler = assembler;
    }

    @Override
    public MirrorExternalPayerMarkResponse unmarkMirrorExternalPayer(Long studentId, Long markId, UnmarkMirrorExternalPayerRequest request) {
        recorder.endStudentMark(studentId, markId, request.reason().trim());
        return assembler.assembleOne(studentId, markId);
    }
}
