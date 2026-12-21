package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.service.TemporaryCredentialsReissuer;
import com.red_escuela.backend.identity.specialist.StudentOnlyTargetPolicy;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ResetStudentPasswordService implements ResetStudentPasswordUseCase {

    private final TemporaryCredentialsReissuer temporaryCredentialsReissuer;
    private final StudentOnlyTargetPolicy studentOnlyTargetPolicy;

    public ResetStudentPasswordService(TemporaryCredentialsReissuer temporaryCredentialsReissuer,
                                       StudentOnlyTargetPolicy studentOnlyTargetPolicy) {
        this.temporaryCredentialsReissuer = temporaryCredentialsReissuer;
        this.studentOnlyTargetPolicy = studentOnlyTargetPolicy;
    }

    @Override
    public void resetPassword(Long studentId) {
        studentOnlyTargetPolicy.requireStudentOnly(studentId);
        temporaryCredentialsReissuer.reissueForStudent(studentId);
    }
}
