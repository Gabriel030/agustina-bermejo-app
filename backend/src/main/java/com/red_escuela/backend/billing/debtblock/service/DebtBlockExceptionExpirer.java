package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DebtBlockExceptionExpirer {

    private static final String EXPIRY_REASON = "Terminó el período para el que se otorgó la habilitación";

    private final DebtBlockExceptionRepository repository;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DebtBlockExceptionExpirer(DebtBlockExceptionRepository repository, AuditTrail auditTrail, Clock clock) {
        this.repository = repository;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public int expireDue() {
        LocalDateTime now = LocalDateTime.now(clock);
        return expire(repository.findDueToExpire(now), now);
    }

    @Transactional
    public int expireDueOfStudent(Long studentId) {
        LocalDateTime now = LocalDateTime.now(clock);
        return expire(repository.findDueToExpireOfStudent(studentId, now), now);
    }

    private int expire(List<DebtBlockException> due, LocalDateTime now) {
        for (DebtBlockException exception : due) {
            exception.expire(now);
            repository.saveAndFlush(exception);
            auditTrail.record(new AuditRecord(AuditAction.DEBT_BLOCK_EXCEPTION_EXPIRED, AuditEntityType.DEBT_BLOCK_EXCEPTION, exception.getId(),
                    "{\"studentId\":" + exception.getStudentId() + ",\"context\":\"" + exception.getContext() + "\",\"termId\":" + exception.getTermId() + "}", null,
                    EXPIRY_REASON));
        }
        return due.size();
    }
}
