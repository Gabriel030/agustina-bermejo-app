package com.red_escuela.backend.billing.mirror.usecase;

import com.red_escuela.backend.billing.api.MirrorExternalPayerRecorder;
import com.red_escuela.backend.billing.mirror.dto.MarkMirrorExternalPayerRequest;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerMarkResponse;
import com.red_escuela.backend.billing.mirror.service.MirrorExternalPayerAssembler;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class MarkMirrorExternalPayerService implements MarkMirrorExternalPayerUseCase {

    private final MirrorExternalPayerRecorder recorder;
    private final MirrorExternalPayerAssembler assembler;

    public MarkMirrorExternalPayerService(MirrorExternalPayerRecorder recorder, MirrorExternalPayerAssembler assembler) {
        this.recorder = recorder;
        this.assembler = assembler;
    }

    @Override
    public MirrorExternalPayerMarkResponse markMirrorExternalPayer(Long studentId, MarkMirrorExternalPayerRequest request) {
        Long markId = recorder.markStudent(studentId, request.programEnrollmentId(), request.reason().trim());
        return assembler.assembleOne(studentId, markId);
    }
}
