package com.red_escuela.backend.identity.usecase.staff;

public interface RevokeStaffPasskeysUseCase {
    void revokePasskeys(Long staffId, String reason);
}
