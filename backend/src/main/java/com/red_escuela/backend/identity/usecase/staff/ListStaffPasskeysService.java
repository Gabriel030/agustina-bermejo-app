package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;
import com.red_escuela.backend.identity.service.PersonPasskeysAdminReader;
import com.red_escuela.backend.identity.service.StaffPasskeyTargetResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListStaffPasskeysService implements ListStaffPasskeysUseCase {
    private final StaffPasskeyTargetResolver staffPasskeyTargetResolver;
    private final PersonPasskeysAdminReader personPasskeysAdminReader;

    public ListStaffPasskeysService(StaffPasskeyTargetResolver staffPasskeyTargetResolver,
                                    PersonPasskeysAdminReader personPasskeysAdminReader) {
        this.staffPasskeyTargetResolver = staffPasskeyTargetResolver;
        this.personPasskeysAdminReader = personPasskeysAdminReader;
    }

    @Override
    public PersonPasskeyListResponse listPasskeys(Long staffId) {
        Long personId = staffPasskeyTargetResolver.resolveManageablePersonId(staffId);
        return personPasskeysAdminReader.read(personId);
    }
}
