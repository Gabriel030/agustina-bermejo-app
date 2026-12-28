package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.service.StudentEmailVerificationResendTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ResendStudentEmailVerificationService implements ResendStudentEmailVerificationUseCase {

    private final StudentEmailVerificationResendTransaction studentEmailVerificationResendTransaction;

    public ResendStudentEmailVerificationService(
            StudentEmailVerificationResendTransaction studentEmailVerificationResendTransaction) {
        this.studentEmailVerificationResendTransaction = studentEmailVerificationResendTransaction;
    }

    @Override
    public void resend(Long studentId) {
        studentEmailVerificationResendTransaction.resend(studentId);
    }
}
