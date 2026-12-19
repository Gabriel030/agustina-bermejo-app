package com.red_escuela.backend.billing.mirror.usecase;

import com.red_escuela.backend.billing.api.MirrorExternalPayerRecorder;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerOverviewResponse;
import com.red_escuela.backend.billing.mirror.dto.MirrorExternalPayerStatusResponse;
import com.red_escuela.backend.billing.mirror.repository.MirrorExternalPayerRepository;
import com.red_escuela.backend.billing.mirror.service.MirrorExternalPayerAssembler;
import com.red_escuela.backend.identity.api.StudentExistenceChecker;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.transaction.annotation.Transactional;

@UseCase
public class GetMirrorExternalPayerService implements GetMirrorExternalPayerUseCase {

    private final MirrorExternalPayerRecorder recorder;
    private final MirrorExternalPayerRepository repository;
    private final MirrorExternalPayerAssembler assembler;
    private final StudentExistenceChecker studentExistenceChecker;

    public GetMirrorExternalPayerService(MirrorExternalPayerRecorder recorder, MirrorExternalPayerRepository repository,
            MirrorExternalPayerAssembler assembler, StudentExistenceChecker studentExistenceChecker) {
        this.recorder = recorder;
        this.repository = repository;
        this.assembler = assembler;
        this.studentExistenceChecker = studentExistenceChecker;
    }

    @Override
    @Transactional(readOnly = true)
    public MirrorExternalPayerOverviewResponse getMirrorExternalPayerOverview(Long studentId) {
        studentExistenceChecker.requireExistingStudent(studentId);
        return new MirrorExternalPayerOverviewResponse(recorder.markingAvailable(), assembler.assembleAll(studentId));
    }

    @Override
    @Transactional(readOnly = true)
    public MirrorExternalPayerStatusResponse getMirrorExternalPayerStatus(Long studentId) {
        studentExistenceChecker.requireExistingStudent(studentId);
        return new MirrorExternalPayerStatusResponse(recorder.markingAvailable() && repository.existsByStudentIdAndEndedAtIsNull(studentId));
    }
}
