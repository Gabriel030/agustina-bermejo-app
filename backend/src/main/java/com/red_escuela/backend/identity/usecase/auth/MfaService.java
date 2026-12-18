package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.MfaStatusResponse;
import com.red_escuela.backend.identity.dto.MfaVerification;
import com.red_escuela.backend.identity.dto.MfaEnrollment;
import com.red_escuela.backend.identity.dto.MfaEnrollmentStartResponse;
import com.red_escuela.backend.identity.service.MfaTransaction;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class MfaService implements MfaUseCase {
    private final MfaTransaction mfaTransaction;

    public MfaService(MfaTransaction mfaTransaction) {
        this.mfaTransaction = mfaTransaction;
    }

    @Override
    public MfaVerification verify(String challenge, String code) {
        return mfaTransaction.verify(challenge, code);
    }

    @Override
    public MfaEnrollmentStartResponse startEnrollment(String challenge) {
        return mfaTransaction.startEnrollment(challenge);
    }

    @Override
    public MfaEnrollment confirmEnrollment(String challenge, String code) {
        return mfaTransaction.confirmEnrollment(challenge, code);
    }

    @Override
    public List<String> regenerateRecoveryCodes(Long personId, String code) {
        return mfaTransaction.regenerateRecoveryCodes(personId, code);
    }

    @Override
    public MfaStatusResponse status(Long personId) {
        return mfaTransaction.status(personId);
    }

    @Override
    public MfaEnrollmentStartResponse startSelfEnrollment(Long personId, String currentPassword) {
        return mfaTransaction.startSelfEnrollment(personId, currentPassword);
    }

    @Override
    public List<String> confirmSelfEnrollment(Long personId, String code) {
        return mfaTransaction.confirmSelfEnrollment(personId, code);
    }

    @Override
    public void disable(Long personId, String currentPassword, String code) {
        mfaTransaction.disable(personId, currentPassword, code);
    }
}
