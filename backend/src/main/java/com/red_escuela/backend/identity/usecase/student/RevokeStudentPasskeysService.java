package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.service.PasskeysAdminRevocationTransaction;
import com.red_escuela.backend.identity.service.StudentPasskeyTargetResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeStudentPasskeysService implements RevokeStudentPasskeysUseCase {
    private final StudentPasskeyTargetResolver studentPasskeyTargetResolver;
    private final PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction;

    public RevokeStudentPasskeysService(StudentPasskeyTargetResolver studentPasskeyTargetResolver,
                                      PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction) {
        this.studentPasskeyTargetResolver = studentPasskeyTargetResolver;
        this.passkeysAdminRevocationTransaction = passkeysAdminRevocationTransaction;
    }

    @Override
    public void revokePasskeys(Long studentId, String reason) {
        Long personId = studentPasskeyTargetResolver.resolveManageablePersonId(studentId);
        passkeysAdminRevocationTransaction.revokeAll(personId, reason);
    }
}
