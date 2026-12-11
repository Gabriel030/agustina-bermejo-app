package com.red_escuela.backend.evaluation.api;

public interface ExamRegistrationDebtGuardPort {

    void verifyDebtAllowsRegistration(Long studentId);
}
