package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;

public interface ListStaffPasskeysUseCase {
    PersonPasskeyListResponse listPasskeys(Long staffId);
}
