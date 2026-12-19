package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.note.service.WaitlistExpiryCreditNoteRequester;
import com.red_escuela.backend.enrollment.api.CourseWaitlistExpiryBillingPort;
import com.red_escuela.backend.enrollment.api.ExpiredWaitlistEnrollmentFacts;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class WaitlistExpiryRefundReviewPort implements CourseWaitlistExpiryBillingPort {
    private static final Logger log = LoggerFactory.getLogger(WaitlistExpiryRefundReviewPort.class);

    private final CurrentBillingModePort billingMode;
    private final WaitlistExpiryCreditNoteRequester creditNoteRequester;

    public WaitlistExpiryRefundReviewPort(CurrentBillingModePort billingMode, WaitlistExpiryCreditNoteRequester creditNoteRequester) {
        this.billingMode = billingMode;
        this.creditNoteRequester = creditNoteRequester;
    }

    @Override
    public void requestRefundReviewForExpiredWaitlist(ExpiredWaitlistEnrollmentFacts facts) {
        if (billingMode.currentMode() != BillingMode.FULL || !creditNoteRequester.hasPaidAdmissionInvoice(facts.courseEnrollmentId())) {
            return;
        }
        try {
            creditNoteRequester.requestCreditNotesOfPaidAdmission(facts.courseEnrollmentId(), facts.courseName());
        } catch (RuntimeException e) {
            log.error("No se pudo pedir la devolución por vencimiento de lista de espera: inscripcionCurso={}, alumno={}", facts.courseEnrollmentId(), facts.studentId(), e);
        }
    }
}
