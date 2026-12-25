package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("D-570")
class BillingForecastControllerIT extends AbstractMonthlyMetricsIT {

    @Test
    void directorAndAdministrativeReadTheForecastWhileTeachingAndStudentRolesAreForbidden() throws Exception {
        String administrative = newStaff("ADMINISTRATIVO").token();
        String teacher = newStaff("DOCENTE").token();
        String student = newStaff("ALUMNO").token();
        String path = "/billing/forecast?months=1&currency=ARS&programId=" + seedProgram(Currency.ARS);

        mockMvc.perform(get(path).header("Authorization", "Bearer " + directorToken)).andExpect(status().isOk());
        mockMvc.perform(get(path).header("Authorization", "Bearer " + administrative)).andExpect(status().isOk());
        for (String forbidden : List.of(teacher, student)) {
            mockMvc.perform(get(path).header("Authorization", "Bearer " + forbidden)).andExpect(status().isForbidden());
        }
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    @Test
    void paidAndPendingInvoicesOfTheProgramFillTheirLayersInCashBasis() throws Exception {
        LocalDate today = ApplicationTime.today();
        YearMonth currentMonth = YearMonth.from(today);
        Long overdue = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today.minusDays(60),
                today.minusDays(30), "OVERDUE", "300.00", "0.00", null);
        Long programId = seedProgramEnrollmentOn(overdue, Currency.ARS);
        Long dueNextMonth = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today,
                currentMonth.plusMonths(1).atDay(10), "PENDING", "200.00", "0.00", null);
        enrollInvoiceStudentInProgram(dueNextMonth, programId);
        Long paid = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today, today, "PAID",
                "500.00", "0.00", null);
        enrollInvoiceStudentInProgram(paid, programId);
        seedAllocation(arsAccountId, paid, Currency.ARS, "500.00", today);
        jdbc.update("update program_enrollment set status = 'COMPLETED', completion_date = current_date where program_id = ?", programId);

        mockMvc.perform(get("/billing/forecast?months=3&currency=ARS&programId=" + programId).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("ARS"))
                .andExpect(jsonPath("$.cutoffDate").value(today.toString()))
                .andExpect(jsonPath("$.months.length()").value(3))
                .andExpect(jsonPath("$.partialMonth").value(currentMonth.toString()))
                .andExpect(jsonPath("$.ceiling").value(true))
                .andExpect(jsonPath("$.assumptions.scheduledIncreases").value(true))
                .andExpect(jsonPath("$.layers.paid[0].month").value(currentMonth.toString()))
                .andExpect(jsonPath("$.layers.paid[0].amount.amount").value("500.00"))
                .andExpect(jsonPath("$.layers.issued[0].amount.amount").value("300.00"))
                .andExpect(jsonPath("$.layers.issued[1].amount.amount").value("200.00"))
                .andExpect(jsonPath("$.layers.projected[0].amount.amount").value("0.00"))
                .andExpect(jsonPath("$.byOffer").isEmpty())
                .andExpect(jsonPath("$.total.amount").value("1000.00"))
                .andExpect(jsonPath("$.total.currency").value("ARS"));
    }

    @Test
    void courseScopeLeavesOutThePendingInvoicesOfOtherOffers() throws Exception {
        LocalDate today = ApplicationTime.today();
        YearMonth currentMonth = YearMonth.from(today);
        LocalDate nextMonthDue = currentMonth.plusMonths(1).atDay(10);
        Long courseInvoice = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today,
                nextMonthDue, "PENDING", "400.00", "0.00", null);
        Long courseId = seedCourseEnrollmentOn(courseInvoice, Currency.ARS);
        Long programInvoice = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today,
                nextMonthDue, "PENDING", "700.00", "0.00", null);
        Long programId = seedProgramEnrollmentOn(programInvoice, Currency.ARS);
        jdbc.update("update course_enrollment set status = 'APPROVED' where course_id = ?", courseId);
        jdbc.update("update program_enrollment set status = 'COMPLETED', completion_date = current_date where program_id = ?", programId);

        mockMvc.perform(get("/billing/forecast?months=2&currency=ARS&courseId=" + courseId).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.layers.issued[0].amount.amount").value("0.00"))
                .andExpect(jsonPath("$.layers.issued[1].amount.amount").value("400.00"))
                .andExpect(jsonPath("$.total.amount").value("400.00"));
    }

    @Test
    void invalidHorizonsScopesAndAssumptionsAreRejectedWithTheirCodes() throws Exception {
        for (String query : List.of("months=0&currency=ARS", "months=25&currency=ARS", "programId=1&courseId=1&currency=ARS")) {
            mockMvc.perform(get("/billing/forecast?" + query).header("Authorization", "Bearer " + directorToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_FORECAST_REQUEST"));
        }
        mockMvc.perform(get("/billing/forecast?moraPercent=101&currency=ARS").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PERCENTAGE"));
    }

    @Test
    void newAssumptionsAreEchoedAndDefaultToNoYearlyDropAndNoIncrease() throws Exception {
        YearMonth increaseFrom = YearMonth.from(ApplicationTime.today()).plusMonths(1);
        String path = "/billing/forecast?months=3&currency=ARS&programId=" + seedProgram(Currency.ARS);

        mockMvc.perform(get(path).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assumptions.yearlyDropPercent").value(nullValue()))
                .andExpect(jsonPath("$.assumptions.increasePercent").value(0.0))
                .andExpect(jsonPath("$.assumptions.increaseFrom").value(nullValue()))
                .andExpect(jsonPath("$.endings.people").value(0))
                .andExpect(jsonPath("$.endings.monthlyAmount.amount").value("0.00"))
                .andExpect(jsonPath("$.endings.firstMonth").value(nullValue()));
        mockMvc.perform(get(path + "&dropPercentYear=40&increasePercent=10&increaseFrom=" + increaseFrom).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assumptions.yearlyDropPercent").value(40.0))
                .andExpect(jsonPath("$.assumptions.increasePercent").value(10.0))
                .andExpect(jsonPath("$.assumptions.increaseFrom").value(increaseFrom.toString()))
                .andExpect(jsonPath("$.ceiling").value(false));
    }

    @Test
    void increaseWithoutStartMonthStartsAtTheFirstMonthOfTheHorizon() throws Exception {
        YearMonth currentMonth = YearMonth.from(ApplicationTime.today());
        String path = "/billing/forecast?months=3&currency=ARS&increasePercent=10&programId=" + seedProgram(Currency.ARS);

        mockMvc.perform(get(path).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assumptions.increaseFrom").value(currentMonth.toString()));
    }

    @Test
    void monthlyAndYearlyDropTogetherAreRejectedAndYearlyDropAndIncreaseKeepTheirRange() throws Exception {
        mockMvc.perform(get("/billing/forecast?currency=ARS&dropPercent=5&dropPercentYear=20").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FORECAST_REQUEST"));
        for (String query : List.of("dropPercentYear=101", "dropPercentYear=-1", "increasePercent=101", "increasePercent=-1")) {
            mockMvc.perform(get("/billing/forecast?currency=ARS&" + query).header("Authorization", "Bearer " + directorToken))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_PERCENTAGE"));
        }
    }

    @Test
    void offerReportsWhatItCollectedInThePreviousTwelveMonths() throws Exception {
        LocalDate today = ApplicationTime.today();
        Long recent = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today.minusMonths(2),
                today.minusMonths(2), "PAID", "500.00", "0.00", null);
        Long programId = seedProgramEnrollmentOn(recent, Currency.ARS);
        seedAllocation(arsAccountId, recent, Currency.ARS, "500.00", today.minusMonths(2));
        Long tooOld = seedInvoice(arsAccountId, Currency.ARS, InvoiceType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, today.minusMonths(14),
                today.minusMonths(14), "PAID", "70.00", "0.00", null);
        enrollInvoiceStudentInProgram(tooOld, programId);
        seedAllocation(arsAccountId, tooOld, Currency.ARS, "70.00", today.minusMonths(13));
        jdbc.update("update program_enrollment set status = 'COMPLETED', completion_date = current_date where program_id = ?", programId);

        mockMvc.perform(get("/billing/forecast?months=3&currency=ARS&programId=" + programId).header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byOffer.length()").value(1))
                .andExpect(jsonPath("$.byOffer[0].offerId").value(programId))
                .andExpect(jsonPath("$.byOffer[0].activeStudents").value(0))
                .andExpect(jsonPath("$.byOffer[0].previousTwelveMonthsPaid.amount").value("500.00"))
                .andExpect(jsonPath("$.byOffer[0].changeVsPreviousPercent").isNumber());
    }
}
