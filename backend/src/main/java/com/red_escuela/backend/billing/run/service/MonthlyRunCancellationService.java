package com.red_escuela.backend.billing.run.service;

import com.red_escuela.backend.billing.note.domain.CancelMonthlyRunInvoicesCommand;
import com.red_escuela.backend.billing.note.domain.CreditNote;
import com.red_escuela.backend.billing.note.service.CancelMonthlyRunInvoicesOperation;
import com.red_escuela.backend.billing.operation.AuthorizationPendingException;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRun;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunMode;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationFingerprint;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationLine;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationOutcome;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationPreview;
import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationPreviewResult;
import com.red_escuela.backend.billing.run.exception.MonthlyInvoiceRunNotFoundException;
import com.red_escuela.backend.billing.run.exception.MonthlyRunCancellationNotAllowedException;
import com.red_escuela.backend.billing.run.exception.MonthlyRunCancellationPreviewExpiredException;
import com.red_escuela.backend.billing.run.exception.MonthlyRunCancellationPreviewNotFoundException;
import com.red_escuela.backend.billing.run.exception.MonthlyRunCancellationPreviewStaleException;
import com.red_escuela.backend.billing.run.exception.MonthlyRunCancellationReasonInvalidException;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunRepository;
import com.red_escuela.backend.billing.run.repository.MonthlyRunCancellationPreviewRepository;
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
public class MonthlyRunCancellationService {
    private static final int MIN_REASON_LENGTH = 10;
    private static final int MAX_REASON_LENGTH = 500;

    private final MonthlyInvoiceRunRepository runs;
    private final MonthlyRunCancellationPreviewRepository previews;
    private final MonthlyRunCancellationAssessor assessor;
    private final BillingOperationPipeline pipeline;
    private final CancelMonthlyRunInvoicesOperation operation;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public MonthlyRunCancellationService(MonthlyInvoiceRunRepository runs, MonthlyRunCancellationPreviewRepository previews, MonthlyRunCancellationAssessor assessor,
                                         BillingOperationPipeline pipeline, CancelMonthlyRunInvoicesOperation operation, AuditTrail auditTrail, Clock clock) {
        this.runs = runs;
        this.previews = previews;
        this.assessor = assessor;
        this.pipeline = pipeline;
        this.operation = operation;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public MonthlyRunCancellationPreviewResult preview(Long monthlyRunId, Long personId) {
        requireRealRun(runs.findById(monthlyRunId).orElseThrow(() -> new MonthlyInvoiceRunNotFoundException(monthlyRunId)));
        List<MonthlyRunCancellationLine> lines = assessor.assessInvoicesOf(monthlyRunId, personId);
        List<Long> cancellable = lines.stream().filter(MonthlyRunCancellationLine::cancellable).map(MonthlyRunCancellationLine::invoiceId).toList();
        MonthlyRunCancellationPreview preview = previews.save(MonthlyRunCancellationPreview.create(monthlyRunId, personId, LocalDateTime.now(clock),
                MonthlyRunCancellationFingerprint.of(lines), cancellable, lines.size() - cancellable.size()));
        return new MonthlyRunCancellationPreviewResult(preview, lines);
    }

    @Transactional
    public MonthlyRunCancellationOutcome execute(Long monthlyRunId, Long previewId, String reason, Long personId) {
        String cleanReason = reason == null ? "" : reason.strip();
        if (cleanReason.length() < MIN_REASON_LENGTH || cleanReason.length() > MAX_REASON_LENGTH) {
            throw new MonthlyRunCancellationReasonInvalidException();
        }
        requireRealRun(runs.findByIdForUpdate(monthlyRunId).orElseThrow(() -> new MonthlyInvoiceRunNotFoundException(monthlyRunId)));
        MonthlyRunCancellationPreview preview = previews.findByIdAndRunIdForUpdate(previewId, monthlyRunId)
                .orElseThrow(() -> new MonthlyRunCancellationPreviewNotFoundException(previewId));
        if (preview.executed()) {
            return MonthlyRunCancellationOutcome.of(preview, true);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (preview.expiredAt(now)) {
            throw new MonthlyRunCancellationPreviewExpiredException(previewId);
        }
        if (!MonthlyRunCancellationFingerprint.of(assessor.assessInvoicesOf(monthlyRunId, personId)).equals(preview.getFingerprint())) {
            throw new MonthlyRunCancellationPreviewStaleException(previewId);
        }
        List<CreditNote> notes = pipeline.runOperation(operation,
                new CancelMonthlyRunInvoicesCommand(monthlyRunId, previewId, preview.getCancellableInvoiceIds(), cleanReason, personId))
                .resultOrThrowIfAwaitingAuthorization(AuthorizationPendingException::new);
        preview.markExecuted(personId, now, cleanReason, notes.stream().map(CreditNote::getInvoiceId).sorted().toList(), notes.stream().map(CreditNote::getId).sorted().toList());
        previews.save(preview);
        auditTrail.record(new AuditRecord(AuditAction.MONTHLY_RUN_INVOICES_CANCELLED, AuditEntityType.MONTHLY_INVOICE_RUN, monthlyRunId, null,
                "previewId=" + previewId + ", cancelled=" + notes.size() + ", skipped=" + preview.getSkippedCount(), cleanReason));
        return MonthlyRunCancellationOutcome.of(preview, false);
    }

    private void requireRealRun(MonthlyInvoiceRun run) {
        if (run.getMode() != MonthlyInvoiceRunMode.REAL) {
            throw new MonthlyRunCancellationNotAllowedException(run.getId(), "it is a simulation");
        }
    }
}
