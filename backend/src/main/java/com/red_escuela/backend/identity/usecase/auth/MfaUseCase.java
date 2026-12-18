package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.MfaStatusResponse;
import com.red_escuela.backend.identity.dto.MfaVerification;
import com.red_escuela.backend.identity.dto.MfaEnrollment;
import com.red_escuela.backend.identity.dto.MfaEnrollmentStartResponse;

import java.util.List;

public interface MfaUseCase {
    MfaVerification verify(String challenge, String code);

    MfaEnrollmentStartResponse startEnrollment(String challenge);

    MfaEnrollment confirmEnrollment(String challenge, String code);

    List<String> regenerateRecoveryCodes(Long personId, String code);

    MfaStatusResponse status(Long personId);

    MfaEnrollmentStartResponse startSelfEnrollment(Long personId, String currentPassword);

    List<String> confirmSelfEnrollment(Long personId, String code);

    void disable(Long personId, String currentPassword, String code);
}
