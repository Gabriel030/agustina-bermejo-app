package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;

public interface ListStudentPasskeysUseCase {
    PersonPasskeyListResponse listPasskeys(Long studentId);
}
