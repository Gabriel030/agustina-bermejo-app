package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.note.service.SuspendedCourseSettlement;
import com.red_escuela.backend.enrollment.api.CourseSuspensionBillingPort;
import com.red_escuela.backend.enrollment.api.CourseSuspensionMoney;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class CourseSuspensionSettlementAdapter implements CourseSuspensionBillingPort {

    private final SuspendedCourseSettlement settlement;
    private final CurrentBillingModePort billingMode;

    public CourseSuspensionSettlementAdapter(SuspendedCourseSettlement settlement, CurrentBillingModePort billingMode) {
        this.settlement = settlement;
        this.billingMode = billingMode;
    }

    @Override
    public CourseSuspensionMoney previewSettlement(List<Long> courseEnrollmentIds, YearMonth lastDictatedMonth, LocalDate suspendedOn) {
        return billingMode.currentMode().isEnabled()
                ? settlement.previewSettlement(courseEnrollmentIds, lastDictatedMonth, suspendedOn)
                : CourseSuspensionMoney.withoutBilling();
    }

    @Override
    public void settleSuspendedCourse(List<Long> courseEnrollmentIds, YearMonth lastDictatedMonth, LocalDate suspendedOn, String reason) {
        if (billingMode.currentMode().isEnabled()) {
            settlement.settle(courseEnrollmentIds, lastDictatedMonth, suspendedOn, reason);
        }
    }
}
