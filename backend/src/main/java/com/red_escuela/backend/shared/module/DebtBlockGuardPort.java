package com.red_escuela.backend.shared.module;

public interface DebtBlockGuardPort {

    void verifyAllowed(Long studentId, DebtBlockContext context, DebtBlockOverride override);
}
