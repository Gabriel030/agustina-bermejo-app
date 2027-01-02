package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingPreview;
import com.red_escuela.backend.billing.invoice.operation.InvoiceIssuingPreviewer;
import com.red_escuela.backend.enrollment.api.CourseAdmissionChargePreview;
import com.red_escuela.backend.enrollment.api.CourseAdmissionChargePreviewPort;
import com.red_escuela.backend.enrollment.api.CourseInstallmentCharge;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.red_escuela.backend.shared.domain.Money;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
public class CourseAdmissionChargePreviewer implements CourseAdmissionChargePreviewPort {

    private final InvoiceIssuingPreviewer previewer;
    private final Clock clock;

    public CourseAdmissionChargePreviewer(InvoiceIssuingPreviewer previewer, Clock clock) {
        this.previewer = previewer;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public CourseAdmissionChargePreview previewCourseAdmissionCharge(Long studentId, Long courseId, Long academicOfferingCycleId, LocalDate courseStart,
                                                                    Integer durationMonths) {
        LocalDate today = LocalDate.now(clock);
        List<YearMonth> admissionPeriods = InvoiceIssuingRequestFactory.courseAdmissionPeriods(courseStart, today, durationMonths);
        List<CourseInstallmentCharge> installments = new ArrayList<>();
        List<CourseInstallmentCharge> remainingInstallments = new ArrayList<>();
        Money total = null;
        for (YearMonth period : InvoiceIssuingRequestFactory.courseInstallmentPeriods(courseStart, today, durationMonths)) {
            InvoiceIssuingPreview preview = previewer.previewInvoiceIssuing(InvoiceIssuingRequestFactory.createCourseAdmissionRequest(studentId, courseId,
                    academicOfferingCycleId, courseStart, today, period));
            switch (preview) {
                case InvoiceIssuingPreview.InvoiceWouldBeIssued issued -> {
                    Money amount = issued.total().value();
                    if (admissionPeriods.contains(period)) {
                        installments.add(new CourseInstallmentCharge(period, amount));
                        total = total == null ? amount : total.plus(amount);
                    } else {
                        remainingInstallments.add(new CourseInstallmentCharge(period, amount));
                    }
                }
                case InvoiceIssuingPreview.InvoiceWouldBeAlreadyIssued duplicated -> {
                    return CourseAdmissionChargePreview.alreadyCharged(duplicated.invoiceId());
                }
                case InvoiceIssuingPreview.InvoiceWouldBeRejected rejected -> {
                    return CourseAdmissionChargePreview.rejected(rejected.evaluationResult().describeDenials());
                }
            }
        }
        return CourseAdmissionChargePreview.chargeable(total, installments, remainingInstallments);
    }
}
