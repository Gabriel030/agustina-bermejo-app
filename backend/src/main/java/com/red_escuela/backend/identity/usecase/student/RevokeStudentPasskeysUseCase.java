package com.red_escuela.backend.identity.usecase.student;

public interface RevokeStudentPasskeysUseCase {
    void revokePasskeys(Long studentId, String reason);
}
