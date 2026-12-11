package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-142")
@Tag("D-251")
@Tag("D-032")
@com.red_escuela.backend.testsupport.SlowTest(reason = "walks a lective year month by month running the monthly job several times per month", maxSeconds = 300)
class NoDoubleChargeStudentLifecycleIT extends AbstractInvoiceSequenceTest {

    private static final YearMonth JANUARY = YearMonth.of(2026, 1);

    private record Setup(Career career, Year year, Long cohortId, Long enrollmentId) {
    }

    private Setup enrolledInMarch() {
        Career career = newCareer();
        Year year = newYear(career, 2026, 10, 1, 2, null);
        Long cohort = newCohort(year, CohortIntake.FIRST, date(2026, 3, 2));
        today(date(2026, 1, 15));
        Long enrollment = newEnrollment(career, cohort, PaymentPlanCadence.MONTHLY, JANUARY, date(2026, 1, 15));
        issueEntryFee(enrollment);
        return new Setup(career, year, cohort, enrollment);
    }

    private List<Map<String, Object>> issuedInvoices(Long enrollmentId) {
        return jdbcTemplate.queryForList("""
                select i.id, i.total, i.payment_status, i.document_status, l.period
                from invoice i join invoice_line l on l.invoice_id = i.id where l.program_enrollment_id = ?
                order by i.id
                """, enrollmentId);
    }

    private Long reEnrollTheSameStudent(Setup setup, Long previousEnrollmentId, LocalDate on) {
        return transactionTemplate.execute(status -> {
            ProgramEnrollment previous = entityManager.find(ProgramEnrollment.class, previousEnrollmentId);
            ProgramEnrollment enrollment = new ProgramEnrollment();
            enrollment.setStudent(previous.getStudent());
            enrollment.setProgram(previous.getProgram());
            enrollment.setProgramCohort(previous.getProgramCohort());
            enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
            enrollment.setEnrollmentDate(on.atTime(10, 0));
            entityManager.persist(enrollment);
            PaymentPlanOption option = new PaymentPlanOption();
            option.setProgramId(previous.getProgram().getId());
            option.setDescription("Plan");
            option.setCadence(PaymentPlanCadence.MONTHLY);
            option.setCreatedByPersonId(setup.career().directorId());
            entityManager.persist(option);
            PaymentPlanSelection selection = new PaymentPlanSelection();
            selection.setProgramEnrollment(enrollment);
            selection.setPaymentPlanOption(option);
            selection.setEffectiveFrom(YearMonth.from(on));
            selection.setScopeMonths(10);
            selection.setCreatedByPersonId(setup.career().directorId());
            entityManager.persist(selection);
            return enrollment.getId();
        });
    }

    @Test
    void aWithdrawalInTheMiddleOfTheYearLeavesIssuedInvoicesUntouchedAndTheJobNeverIssuesAgainWhenRunThreeTimesAMonth() {
        Setup setup = enrolledInMarch();
        runEveryMonth(JANUARY, YearMonth.of(2026, 6), () -> { });
        List<Map<String, Object>> issuedBeforeTheWithdrawal = issuedInvoices(setup.enrollmentId());
        today(date(2026, 6, 20));
        setStatus(setup.enrollmentId(), ProgramEnrollmentStatus.WITHDRAWN);

        for (YearMonth month = YearMonth.of(2026, 7); !month.isAfter(YearMonth.of(2026, 12)); month = month.plusMonths(1)) {
            today(month.atDay(1));
            job.run();
            job.run();
            job.run();
        }

        assertThat(issuedInvoices(setup.enrollmentId())).isEqualTo(issuedBeforeTheWithdrawal);
        assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
        invariantChecker.assertAllBillingInvariantsHold();
    }

    @Test
    void aStudentWhoReEnrollsTheMonthAfterTheWithdrawalIsNotChargedTheSamePeriodNorTheSameEnrollmentFeeTwice() {
        Setup setup = enrolledInMarch();
        runEveryMonth(JANUARY, YearMonth.of(2026, 5), () -> { });
        today(date(2026, 5, 25));
        setStatus(setup.enrollmentId(), ProgramEnrollmentStatus.WITHDRAWN);
        today(date(2026, 6, 10));
        Long second = reEnrollTheSameStudent(setup, setup.enrollmentId(), date(2026, 6, 10));

        runEveryMonth(YearMonth.of(2026, 6), YearMonth.of(2026, 12), () -> { });
        job.run();
        job.run();

        assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
        assertThat(periods(second, FeeType.MONTHLY_INSTALLMENT)).doesNotHaveDuplicates();
        assertThat(periods(setup.enrollmentId(), FeeType.ENROLLMENT_FEE)).hasSizeLessThanOrEqualTo(1);
        invariantChecker.assertAllBillingInvariantsHold();
    }

    @Test
    void aStudentWhoReEnrollsInTheSameMonthOfTheWithdrawalIsNotChargedThatPeriodTwice() {
        Setup setup = enrolledInMarch();
        runEveryMonth(JANUARY, YearMonth.of(2026, 6), () -> { });
        today(date(2026, 6, 20));
        setStatus(setup.enrollmentId(), ProgramEnrollmentStatus.WITHDRAWN);
        Long second = reEnrollTheSameStudent(setup, setup.enrollmentId(), date(2026, 6, 20));

        job.run();
        job.run();
        runEveryMonth(YearMonth.of(2026, 7), YearMonth.of(2026, 12), () -> { });

        assertThat(second).isNotNull();
        assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
        assertThat(periods(second, FeeType.MONTHLY_INSTALLMENT)).doesNotContain(YearMonth.of(2026, 6));
        assertThat(periods(second, FeeType.ENROLLMENT_FEE)).isEmpty();
    }

    @Test
    void aStudentWhoReEnrollsInTheSameMonthIsChargedThatPeriodWhenThePreviousInstallmentWasCancelled() {
        Setup setup = enrolledInMarch();
        runEveryMonth(JANUARY, YearMonth.of(2026, 6), () -> { });
        today(date(2026, 6, 20));
        setStatus(setup.enrollmentId(), ProgramEnrollmentStatus.WITHDRAWN);
        jdbcTemplate.update("update invoice_line set charge_key_released_at = now() where program_enrollment_id = ? and fee_type = 'MONTHLY_INSTALLMENT' and period = ?",
                setup.enrollmentId(), java.sql.Date.valueOf(date(2026, 6, 1)));
        Long second = reEnrollTheSameStudent(setup, setup.enrollmentId(), date(2026, 6, 20));

        job.run();
        job.run();

        assertThat(periods(second, FeeType.MONTHLY_INSTALLMENT)).contains(YearMonth.of(2026, 6));
        assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
    }

    @Test
    void changingThePaymentPlanInTheMiddleOfTheYearKeepsOneInstallmentPerPeriod() {
        Setup setup = enrolledInMarch();
        runEveryMonth(JANUARY, YearMonth.of(2026, 5), () -> { });
        today(date(2026, 6, 1));
        transactionTemplate.executeWithoutResult(status -> {
            PaymentPlanSelection current = entityManager.createQuery(
                    "select s from PaymentPlanSelection s where s.programEnrollment.id = :id and s.effectiveTo is null", PaymentPlanSelection.class)
                    .setParameter("id", setup.enrollmentId()).getSingleResult();
            current.setEffectiveTo(YearMonth.of(2026, 5));
            entityManager.flush();
            PaymentPlanOption option = new PaymentPlanOption();
            option.setProgramId(current.getPaymentPlanOption().getProgramId());
            option.setDescription("Nuevo plan");
            option.setCadence(PaymentPlanCadence.MONTHLY);
            option.setCreatedByPersonId(setup.career().directorId());
            entityManager.persist(option);
            PaymentPlanSelection next = new PaymentPlanSelection();
            next.setProgramEnrollment(current.getProgramEnrollment());
            next.setPaymentPlanOption(option);
            next.setEffectiveFrom(YearMonth.of(2026, 6));
            next.setScopeMonths(10);
            next.setCreatedByPersonId(setup.career().directorId());
            entityManager.persist(next);
        });

        for (YearMonth month = YearMonth.of(2026, 6); !month.isAfter(YearMonth.of(2026, 12)); month = month.plusMonths(1)) {
            today(month.atDay(1));
            job.run();
            job.run();
        }

        assertThat(sequence(setup.enrollmentId())).isEqualTo(expected("M2026-03", "C2026-03..2026-12"));
        assertThat(invariantChecker.aStudentIsChargedEachConceptOnlyOncePerProgramAndPeriod()).isEmpty();
        invariantChecker.assertAllBillingInvariantsHold();
    }
}
