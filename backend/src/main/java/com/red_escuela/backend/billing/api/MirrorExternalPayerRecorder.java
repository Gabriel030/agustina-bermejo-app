package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.mirror.domain.MirrorExternalPayer;
import com.red_escuela.backend.billing.mirror.exception.MirrorMarkingUnavailableException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerAlreadyEndedException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerAlreadyMarkedException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerEnrollmentNotFoundException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerNotFoundException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerStudentNotFoundException;
import com.red_escuela.backend.billing.mirror.repository.MirrorExternalPayerRepository;
import com.red_escuela.backend.enrollment.api.HistoricalEnrollmentRecorder;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.DocumentKey;
import com.red_escuela.backend.identity.api.HistoricalPersonRecorder;
import com.red_escuela.backend.identity.api.StudentExistenceChecker;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class MirrorExternalPayerRecorder {
    private static final String NOT_MARKED = "NOT_MARKED";
    private static final String MARKED = "MARKED";
    private static final String UNDONE_REASON = "Marca deshecha al revertir la importación";

    private final MirrorExternalPayerRepository repository;
    private final HistoricalPersonRecorder personRecorder;
    private final HistoricalEnrollmentRecorder enrollmentRecorder;
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final StudentExistenceChecker studentExistenceChecker;
    private final CurrentBillingModePort billingMode;
    private final CurrentActorFinder actorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public MirrorExternalPayerRecorder(MirrorExternalPayerRepository repository, HistoricalPersonRecorder personRecorder,
            HistoricalEnrollmentRecorder enrollmentRecorder, ProgramEnrollmentFinder programEnrollmentFinder,
            StudentExistenceChecker studentExistenceChecker, CurrentBillingModePort billingMode, CurrentActorFinder actorFinder,
            AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.personRecorder = personRecorder;
        this.enrollmentRecorder = enrollmentRecorder;
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.studentExistenceChecker = studentExistenceChecker;
        this.billingMode = billingMode;
        this.actorFinder = actorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    public boolean markingAvailable() {
        return billingMode.currentMode() != BillingMode.FULL;
    }

    @Transactional(readOnly = true)
    public boolean activeMarkExists(DocumentType type, String number, String programName) {
        Optional<Long> studentId = findStudentId(type, number);
        if (studentId.isEmpty()) {
            return false;
        }
        if (programName.isEmpty()) {
            return repository.existsActive(studentId.get(), null);
        }
        return enrollmentRecorder.findProgramEnrollmentId(type, number, programName)
                .map(enrollmentId -> repository.existsActive(studentId.get(), enrollmentId))
                .orElse(false);
    }

    @Transactional
    public Long recordMark(MirrorExternalPayerMark mark) {
        if (!markingAvailable()) {
            throw new MirrorMarkingUnavailableException();
        }
        Long studentId = findStudentId(mark.documentType(), mark.documentNumber()).orElseThrow(MirrorPayerStudentNotFoundException::new);
        Long enrollmentId = mark.programName().isEmpty() ? null
                : enrollmentRecorder.findProgramEnrollmentId(mark.documentType(), mark.documentNumber(), mark.programName())
                        .orElseThrow(() -> new MirrorPayerEnrollmentNotFoundException(mark.programName()));
        return saveMark(studentId, enrollmentId, mark.reason());
    }

    @Transactional
    public Long markStudent(Long studentId, Long programEnrollmentId, String reason) {
        if (!markingAvailable()) {
            throw new MirrorMarkingUnavailableException();
        }
        studentExistenceChecker.requireExistingStudent(studentId);
        if (programEnrollmentId != null) {
            programEnrollmentFinder.requireOwnedBy(programEnrollmentId, studentId);
        }
        if (repository.existsActive(studentId, programEnrollmentId)) {
            throw new MirrorPayerAlreadyMarkedException();
        }
        return saveMark(studentId, programEnrollmentId, reason);
    }

    @Transactional
    public void endStudentMark(Long studentId, Long markId, String reason) {
        if (!markingAvailable()) {
            throw new MirrorMarkingUnavailableException();
        }
        MirrorExternalPayer payer = repository.findById(markId).filter(found -> found.getStudentId().equals(studentId))
                .orElseThrow(() -> new MirrorPayerNotFoundException(markId));
        if (!payer.isActive()) {
            throw new MirrorPayerAlreadyEndedException(markId);
        }
        saveEnd(payer, reason);
    }

    private Long saveMark(Long studentId, Long enrollmentId, String reason) {
        MirrorExternalPayer payer = repository.saveAndFlush(MirrorExternalPayer.mark(studentId, enrollmentId, reason,
                LocalDateTime.now(clock), actorFinder.currentPersonId()));
        auditTrail.record(new AuditRecord(AuditAction.MIRROR_EXTERNAL_PAYER_MARKED, AuditEntityType.MIRROR_EXTERNAL_PAYER, payer.getId(),
                NOT_MARKED, MARKED, scopeOf(studentId, enrollmentId) + "; " + reason));
        return payer.getId();
    }

    private void saveEnd(MirrorExternalPayer payer, String reason) {
        payer.end(reason, LocalDateTime.now(clock), actorFinder.currentPersonId());
        repository.saveAndFlush(payer);
        auditTrail.record(new AuditRecord(AuditAction.MIRROR_EXTERNAL_PAYER_UNMARKED, AuditEntityType.MIRROR_EXTERNAL_PAYER, payer.getId(),
                MARKED, NOT_MARKED, scopeOf(payer.getStudentId(), payer.getProgramEnrollmentId()) + "; " + reason));
    }

    @Transactional
    public void endMark(Long markId) {
        MirrorExternalPayer payer = repository.findById(markId).orElseThrow(() -> new MirrorPayerNotFoundException(markId));
        if (!payer.isActive()) {
            return;
        }
        saveEnd(payer, UNDONE_REASON);
    }

    private Optional<Long> findStudentId(DocumentType type, String number) {
        return Optional.ofNullable(personRecorder.findStudentIdsByDocuments(List.of(new DocumentKey(type, number)))
                .get(new DocumentKey(type, number)));
    }

    private static String scopeOf(Long studentId, Long enrollmentId) {
        return "studentId=" + studentId + ", programEnrollmentId=" + enrollmentId;
    }
}
