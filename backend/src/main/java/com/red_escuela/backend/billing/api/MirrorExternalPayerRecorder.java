package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.mirror.domain.MirrorExternalPayer;
import com.red_escuela.backend.billing.mirror.exception.MirrorMarkingUnavailableException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerEnrollmentNotFoundException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerNotFoundException;
import com.red_escuela.backend.billing.mirror.exception.MirrorPayerStudentNotFoundException;
import com.red_escuela.backend.billing.mirror.repository.MirrorExternalPayerRepository;
import com.red_escuela.backend.enrollment.api.HistoricalEnrollmentRecorder;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.DocumentKey;
import com.red_escuela.backend.identity.api.HistoricalPersonRecorder;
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
    private final CurrentBillingModePort billingMode;
    private final CurrentActorFinder actorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public MirrorExternalPayerRecorder(MirrorExternalPayerRepository repository, HistoricalPersonRecorder personRecorder,
            HistoricalEnrollmentRecorder enrollmentRecorder, CurrentBillingModePort billingMode, CurrentActorFinder actorFinder,
            AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.personRecorder = personRecorder;
        this.enrollmentRecorder = enrollmentRecorder;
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
        MirrorExternalPayer payer = repository.saveAndFlush(MirrorExternalPayer.mark(studentId, enrollmentId, mark.reason(),
                LocalDateTime.now(clock), actorFinder.currentPersonId()));
        auditTrail.record(new AuditRecord(AuditAction.MIRROR_EXTERNAL_PAYER_MARKED, AuditEntityType.MIRROR_EXTERNAL_PAYER, payer.getId(),
                NOT_MARKED, MARKED, scopeOf(studentId, enrollmentId) + "; " + mark.reason()));
        return payer.getId();
    }

    @Transactional
    public void endMark(Long markId) {
        MirrorExternalPayer payer = repository.findById(markId).orElseThrow(() -> new MirrorPayerNotFoundException(markId));
        if (!payer.isActive()) {
            return;
        }
        payer.end(UNDONE_REASON, LocalDateTime.now(clock), actorFinder.currentPersonId());
        repository.saveAndFlush(payer);
        auditTrail.record(new AuditRecord(AuditAction.MIRROR_EXTERNAL_PAYER_UNMARKED, AuditEntityType.MIRROR_EXTERNAL_PAYER, payer.getId(),
                MARKED, NOT_MARKED, scopeOf(payer.getStudentId(), payer.getProgramEnrollmentId()) + "; " + UNDONE_REASON));
    }

    private Optional<Long> findStudentId(DocumentType type, String number) {
        return Optional.ofNullable(personRecorder.findStudentIdsByDocuments(List.of(new DocumentKey(type, number)))
                .get(new DocumentKey(type, number)));
    }

    private static String scopeOf(Long studentId, Long enrollmentId) {
        return "studentId=" + studentId + ", programEnrollmentId=" + enrollmentId;
    }
}
