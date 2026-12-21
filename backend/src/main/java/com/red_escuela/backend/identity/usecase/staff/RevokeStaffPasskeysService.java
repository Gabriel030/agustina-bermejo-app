package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.service.PasskeysAdminRevocationTransaction;
import com.red_escuela.backend.identity.service.StaffPasskeyTargetResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeStaffPasskeysService implements RevokeStaffPasskeysUseCase {
    private final StaffPasskeyTargetResolver staffPasskeyTargetResolver;
    private final PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction;

    public RevokeStaffPasskeysService(StaffPasskeyTargetResolver staffPasskeyTargetResolver,
                                      PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction) {
        this.staffPasskeyTargetResolver = staffPasskeyTargetResolver;
        this.passkeysAdminRevocationTransaction = passkeysAdminRevocationTransaction;
    }

    @Override
    public void revokePasskeys(Long staffId, String reason) {
        Long personId = staffPasskeyTargetResolver.resolveManageablePersonId(staffId);
        passkeysAdminRevocationTransaction.revokeAll(personId, reason);
    }
}
