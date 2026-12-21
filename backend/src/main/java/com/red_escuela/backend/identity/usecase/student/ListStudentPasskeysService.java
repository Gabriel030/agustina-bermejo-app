package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;
import com.red_escuela.backend.identity.service.PersonPasskeysAdminReader;
import com.red_escuela.backend.identity.service.StudentPasskeyTargetResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListStudentPasskeysService implements ListStudentPasskeysUseCase {
    private final StudentPasskeyTargetResolver studentPasskeyTargetResolver;
    private final PersonPasskeysAdminReader personPasskeysAdminReader;

    public ListStudentPasskeysService(StudentPasskeyTargetResolver studentPasskeyTargetResolver,
                                    PersonPasskeysAdminReader personPasskeysAdminReader) {
        this.studentPasskeyTargetResolver = studentPasskeyTargetResolver;
        this.personPasskeysAdminReader = personPasskeysAdminReader;
    }

    @Override
    public PersonPasskeyListResponse listPasskeys(Long studentId) {
        Long personId = studentPasskeyTargetResolver.resolveManageablePersonId(studentId);
        return personPasskeysAdminReader.read(personId);
    }
}
