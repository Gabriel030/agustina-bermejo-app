package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.dto.PersonPasskeyListResponse;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.exception.StudentNotFoundException;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.service.PersonPasskeysAdminReader;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.StudentOnlyTargetPolicy;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListStudentPasskeysService implements ListStudentPasskeysUseCase {
    private final PasskeySettings passkeySettings;
    private final StudentRepository studentRepository;
    private final StudentOnlyTargetPolicy studentOnlyTargetPolicy;
    private final PersonPasskeysAdminReader personPasskeysAdminReader;

    public ListStudentPasskeysService(PasskeySettings passkeySettings, StudentRepository studentRepository,
                                      StudentOnlyTargetPolicy studentOnlyTargetPolicy,
                                      PersonPasskeysAdminReader personPasskeysAdminReader) {
        this.passkeySettings = passkeySettings;
        this.studentRepository = studentRepository;
        this.studentOnlyTargetPolicy = studentOnlyTargetPolicy;
        this.personPasskeysAdminReader = personPasskeysAdminReader;
    }

    @Override
    public PersonPasskeyListResponse listPasskeys(Long studentId) {
        passkeySettings.requireEnabled();
        Student student = studentRepository.findById(studentId).orElseThrow(() -> new StudentNotFoundException(studentId));
        studentOnlyTargetPolicy.requireStudentOnly(studentId);
        return personPasskeysAdminReader.read(student.getPerson().getId());
    }
}
