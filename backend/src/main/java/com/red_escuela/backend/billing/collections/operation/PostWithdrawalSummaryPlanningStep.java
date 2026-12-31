package com.red_escuela.backend.billing.collections.operation;

import com.red_escuela.backend.billing.collections.service.ReminderPolicyResolver;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.ToIntFunction;
import com.red_escuela.backend.academicstructure.api.BusinessDayCalendar;
import com.red_escuela.backend.billing.collections.domain.NonBusinessDays;
import com.red_escuela.backend.billing.collections.domain.PostWithdrawalSummaryCandidate;
import com.red_escuela.backend.billing.collections.domain.PostWithdrawalSummarySchedule;
import com.red_escuela.backend.billing.collections.domain.WithdrawnEnrollmentDebtLine;
import com.red_escuela.backend.billing.collections.repository.PostWithdrawalSummaryStore;
import com.red_escuela.backend.billing.collections.service.PendingReceiptProtectionWindow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class PostWithdrawalSummaryPlanningStep {
    private static final Logger log = LoggerFactory.getLogger(PostWithdrawalSummaryPlanningStep.class);
    private static final int CALENDAR_DAYS_FROM_MONTH_START = 14;

    private final PostWithdrawalSummaryStore summaryStore;
    private final StudentPostWithdrawalSummaryRecorder summaryRecorder;
    private final ReminderPolicyResolver policyResolver;
    private final BusinessDayCalendar businessDayCalendar;
    private final PendingReceiptProtectionWindow protectionWindow;

    public PostWithdrawalSummaryPlanningStep(PostWithdrawalSummaryStore summaryStore, StudentPostWithdrawalSummaryRecorder summaryRecorder,
                                             ReminderPolicyResolver policyResolver, BusinessDayCalendar businessDayCalendar,
                                             PendingReceiptProtectionWindow protectionWindow) {
        this.summaryStore = summaryStore;
        this.summaryRecorder = summaryRecorder;
        this.policyResolver = policyResolver;
        this.businessDayCalendar = businessDayCalendar;
        this.protectionWindow = protectionWindow;
    }

    public int planPostWithdrawalSummariesOf(LocalDate businessDate) {
        NonBusinessDays nonBusinessDays = nonBusinessDaysFromStartOfMonthTo(businessDate);
        LocalDate summaryDay = PostWithdrawalSummarySchedule.summaryDayOfMonth(YearMonth.from(businessDate), nonBusinessDays);
        List<WithdrawnEnrollmentDebtLine> debtLines = summaryStore.findPendingDebtLinesOfWithdrawnEnrollments(businessDate, summaryDay, protectionWindow.earliestProtectedUploadDateAsOf(businessDate));
        Map<List<Long>, Integer> monthsByEnrollment = new HashMap<>();
        ToIntFunction<WithdrawnEnrollmentDebtLine> summaryMonthsOf = line -> monthsByEnrollment.computeIfAbsent(
                Arrays.asList(line.programEnrollmentId(), line.courseEnrollmentId()),
                key -> policyResolver.settingsFor(policyResolver.findTargetOfEnrollment(line.programEnrollmentId(), line.courseEnrollmentId()), businessDate)
                        .postWithdrawalSummaryMonths());
        int recorded = 0;
        for (PostWithdrawalSummaryCandidate candidate : PostWithdrawalSummaryCandidate.groupDueOn(debtLines, businessDate, summaryMonthsOf, nonBusinessDays)) {
            try {
                summaryRecorder.recordSummaryOf(candidate, businessDate);
                recorded++;
            } catch (RuntimeException failure) {
                log.warn("Falló el resumen post-baja: alumno={}, fecha={}", candidate.studentId(), businessDate, failure);
            }
        }
        log.info("Resumen post-baja planificado: fecha={}, alumnos={}", businessDate, recorded);
        return recorded;
    }

    private NonBusinessDays nonBusinessDaysFromStartOfMonthTo(LocalDate businessDate) {
        Set<LocalDate> holidays = new HashSet<>();
        LocalDate firstDay = businessDate.withDayOfMonth(1);
        LocalDate lastDay = businessDate.isAfter(firstDay.plusDays(CALENDAR_DAYS_FROM_MONTH_START)) ? businessDate : firstDay.plusDays(CALENDAR_DAYS_FROM_MONTH_START);
        for (LocalDate day = firstDay; !day.isAfter(lastDay); day = day.plusDays(1)) {
            if (!businessDayCalendar.isBusinessDay(day)) {
                holidays.add(day);
            }
        }
        return new NonBusinessDays(holidays);
    }
}
