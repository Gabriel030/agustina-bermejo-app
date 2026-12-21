package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.exception.StudentNotFoundException;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.service.PasskeysAdminRevocationTransaction;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.StudentOnlyTargetPolicy;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RevokeStudentPasskeysService implements RevokeStudentPasskeysUseCase {
    private final PasskeySettings passkeySettings;
    private final StudentRepository studentRepository;
    private final StudentOnlyTargetPolicy studentOnlyTargetPolicy;
    private final CurrentActorFinder currentActorFinder;
    private final PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction;

    public RevokeStudentPasskeysService(PasskeySettings passkeySettings, StudentRepository studentRepository,
                                        StudentOnlyTargetPolicy studentOnlyTargetPolicy, CurrentActorFinder currentActorFinder,
                                        PasskeysAdminRevocationTransaction passkeysAdminRevocationTransaction) {
        this.passkeySettings = passkeySettings;
        this.studentRepository = studentRepository;
        this.studentOnlyTargetPolicy = studentOnlyTargetPolicy;
        this.currentActorFinder = currentActorFinder;
        this.passkeysAdminRevocationTransaction = passkeysAdminRevocationTransaction;
    }

    @Override
    public void revokePasskeys(Long studentId, String reason) {
        passkeySettings.requireEnabled();
        Student student = studentRepository.findById(studentId).orElseThrow(() -> new StudentNotFoundException(studentId));
        studentOnlyTargetPolicy.requireStudentOnly(studentId);
        passkeysAdminRevocationTransaction.revokeAll(student.getPerson().getId(), currentActorFinder.currentPersonId(), reason);
    }
}
