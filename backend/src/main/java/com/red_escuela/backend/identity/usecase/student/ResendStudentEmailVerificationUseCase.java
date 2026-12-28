package com.red_escuela.backend.identity.usecase.student;

public interface ResendStudentEmailVerificationUseCase {

    void resend(Long studentId);
}
