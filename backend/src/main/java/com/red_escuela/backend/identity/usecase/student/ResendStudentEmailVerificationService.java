package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.api.EmailVerificationSender;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.EmailAlreadyVerifiedException;
import com.red_escuela.backend.identity.exception.EmailVerificationAddressMissingException;
import com.red_escuela.backend.identity.exception.StudentNotFoundException;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.specialist.EmailVerificationResendCooldown;
import com.red_escuela.backend.identity.specialist.StudentOnlyTargetPolicy;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.transaction.annotation.Transactional;

@UseCase
public class ResendStudentEmailVerificationService implements ResendStudentEmailVerificationUseCase {

    private final StudentOnlyTargetPolicy studentOnlyTargetPolicy;
    private final StudentRepository studentRepository;
    private final PersonRepository personRepository;
    private final EmailVerificationResendCooldown resendCooldown;
    private final EmailVerificationSender emailVerificationSender;
    private final AuditTrail auditTrail;

    public ResendStudentEmailVerificationService(StudentOnlyTargetPolicy studentOnlyTargetPolicy,
                                                 StudentRepository studentRepository, PersonRepository personRepository,
                                                 EmailVerificationResendCooldown resendCooldown,
                                                 EmailVerificationSender emailVerificationSender, AuditTrail auditTrail) {
        this.studentOnlyTargetPolicy = studentOnlyTargetPolicy;
        this.studentRepository = studentRepository;
        this.personRepository = personRepository;
        this.resendCooldown = resendCooldown;
        this.emailVerificationSender = emailVerificationSender;
        this.auditTrail = auditTrail;
    }

    @Override
    @Transactional
    public void resend(Long studentId) {
        studentOnlyTargetPolicy.requireStudentOnly(studentId);
        Long personId = studentRepository.findById(studentId)
                .orElseThrow(() -> new StudentNotFoundException(studentId))
                .getPerson().getId();
        Person person = personRepository.findByIdForUpdate(personId)
                .orElseThrow(() -> new StudentNotFoundException(studentId));
        if (Boolean.TRUE.equals(person.getEmailVerified())) {
            throw new EmailAlreadyVerifiedException(studentId);
        }
        if (person.emailValue() == null || person.emailValue().isBlank()) {
            throw new EmailVerificationAddressMissingException(studentId);
        }
        resendCooldown.requireElapsed(personId);
        emailVerificationSender.sendVerificationToStudent(studentId);
        auditTrail.record(new AuditRecord(AuditAction.EMAIL_VERIFICATION_RESENT_BY_STAFF, AuditEntityType.PERSON, personId,
                null, null, "Reenvío desde el padrón de alumnos"));
    }
}
