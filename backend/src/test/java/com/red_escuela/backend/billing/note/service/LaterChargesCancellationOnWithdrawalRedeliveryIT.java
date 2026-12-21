package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.billing.invariant.BillingInvariantChecker;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.enrollment.api.WithdrawalCause;
import com.red_escuela.backend.enrollment.api.WithdrawnEnrollmentFacts;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.discount.service.StudentDiscountEnrollmentEndService;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentType;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDraftHeader;
import com.red_escuela.backend.billing.invoice.domain.InvoiceFactory;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLineDraft;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.invoice.domain.StudentSnapshot;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.billing.support.PriceFixtures;
import com.red_escuela.backend.enrollment.service.EnrollmentWithdrawal;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static com.red_escuela.backend.billing.account.domain.AccountTestData.ars;
import static com.red_escuela.backend.billing.invoice.domain.InvoiceTestData.ACTOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

@Tag("D-204")
@Tag("D-246")
@Tag("D-296")
class LaterChargesCancellationOnWithdrawalRedeliveryIT extends AbstractInvoiceCancellationIT {
    private static final LocalDate WITHDRAWAL = LocalDate.of(2027, 5, 15);

    @Autowired
    private LaterChargesCancellationOnWithdrawal laterCharges;
    @Autowired
    private ProgramEnrollmentService programEnrollmentService;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ProgramRepository programRepository;
    @Autowired
    private ProgramEnrollmentRepository programEnrollmentRepository;
    @MockitoSpyBean
    private StudentDiscountEnrollmentEndService discountEnrollmentEnd;

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
        reset(discountEnrollmentEnd);
    }

    private void authenticateAs(Staff staff, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(staff.personId().toString(), null, List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private record Enrollment(Long studentId, Long enrollmentId, Invoice may, Invoice june, Invoice july) {
    }

    private ProgramEnrollment newProgramEnrollment(Long studentId) {
        Student student = studentRepository.findById(studentId).orElseThrow();
        Program program = new Program();
        program.setName("Carrera de baja " + System.nanoTime());
        program.setTotalYears(3);
        program.setTotalCreditsRequired(0);
        Program savedProgram = programRepository.save(program);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(savedProgram);
        enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.of(2027, 3, 1, 10, 0));
        return programEnrollmentRepository.save(enrollment);
    }

    private Enrollment enrolledWithMayJuneJulyIssued() {
        Long studentId = newStudentId();
        ProgramEnrollment saved = newProgramEnrollment(studentId);
        return new Enrollment(studentId, saved.getId(), issue(saved, 5), issue(saved, 6), issue(saved, 7));
    }

    private Invoice issue(ProgramEnrollment enrollment, int month) {
        return BillingTestFixtures.invoice().forProgramEnrollment(enrollment).ofType(FeeType.MONTHLY_INSTALLMENT).forPeriod(YearMonth.of(2027, month))
                .dueOn(LocalDate.of(2027, month, 10)).withBaseAmount(ars("80000.00").value()).build();
    }

    private WithdrawnEnrollmentFacts facts(Enrollment enrollment, WithdrawalCause cause) {
        return WithdrawnEnrollmentFacts.ofProgramEnrollment(enrollment.studentId(), enrollment.enrollmentId(), WITHDRAWAL, WITHDRAWAL, cause);
    }

    @Test
    @Tag("C-09")
    void anAdministrativeWithdrawalDeliveredTwiceKeepsASingleRequestAndTouchesNothing() {
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        Enrollment enrollment = enrolledWithMayJuneJulyIssued();
        authenticateAs(newStaff("ADMINISTRATIVO"), "ADMINISTRATIVO");

        deliverTwice(facts(enrollment, WithdrawalCause.VOLUNTARY));

        assertThat(jdbc.queryForObject("select count(distinct authorization_request_id) from authorization_request_invoice where invoice_id in (?, ?)", Long.class,
                enrollment.june().getId(), enrollment.july().getId())).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select count(*) from authorization_request where operation_type = 'CANCEL_INVOICES_AFTER_WITHDRAWAL' and id in "
                + "(select authorization_request_id from authorization_request_invoice where invoice_id = ?)", Long.class, enrollment.june().getId())).isEqualTo(1L);
        assertThat(creditNotesOf(enrollment)).isZero();
        assertThat(paymentStatusOf(enrollment.june().getId())).isEqualTo("PENDING");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-11")
    void aDirectorWithdrawalDeliveredTwiceIssuesOneCreditNotePerInvoiceAndMovesTheAccountOnce() {
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        Enrollment enrollment = enrolledWithMayJuneJulyIssued();
        authenticateAs(newStaff("DIRECTOR"), "DIRECTOR");

        inTransaction(() -> {
            laterCharges.cancelLaterChargesOf(facts(enrollment, WithdrawalCause.VOLUNTARY));
            return null;
        });
        long creditNotesAfterFirst = creditNotesOf(enrollment);
        long entriesAfterFirst = accountEntriesOf(enrollment);
        inTransaction(() -> {
            laterCharges.cancelLaterChargesOf(facts(enrollment, WithdrawalCause.VOLUNTARY));
            return null;
        });

        assertThat(creditNotesAfterFirst).isEqualTo(2L);
        assertThat(creditNotesOf(enrollment)).isEqualTo(creditNotesAfterFirst);
        assertThat(accountEntriesOf(enrollment)).isEqualTo(entriesAfterFirst);
        assertThat(paymentStatusOf(enrollment.june().getId())).isEqualTo("CANCELLED");
        assertThat(paymentStatusOf(enrollment.july().getId())).isEqualTo("CANCELLED");
        assertThat(paymentStatusOf(enrollment.may().getId())).isEqualTo("PENDING");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-11")
    void aCutAfterTheCancellationRollsBackTheWithdrawalTheCreditNotesAndTheAccountMovementsTogetherAndTheRetryConverges() {
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        MutableClock.INSTANCE.setDate(WITHDRAWAL);
        Enrollment enrollment = enrolledWithMayJuneJulyIssued();
        Staff director = newStaff("DIRECTOR");
        authenticateAs(director, "DIRECTOR");
        long entriesBefore = accountEntriesOf(enrollment);
        doAnswer(invocation -> {
            throw new IllegalStateException("cut after the cancellation");
        }).when(discountEnrollmentEnd).endActiveDiscountsOf(any());

        assertThatThrownBy(() -> programEnrollmentService.withdraw(enrollment.enrollmentId(), EnrollmentWithdrawal.voluntaryRegisteredBy(null, director.personId())))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("cut after the cancellation");

        assertThat(programEnrollmentStatus(enrollment)).isEqualTo("ENROLLED");
        assertThat(creditNotesOf(enrollment)).isZero();
        assertThat(accountEntriesOf(enrollment)).isEqualTo(entriesBefore);
        assertThat(paymentStatusOf(enrollment.june().getId())).isEqualTo("PENDING");
        assertThat(paymentStatusOf(enrollment.july().getId())).isEqualTo("PENDING");

        reset(discountEnrollmentEnd);
        programEnrollmentService.withdraw(enrollment.enrollmentId(), EnrollmentWithdrawal.voluntaryRegisteredBy(null, director.personId()));

        assertThat(programEnrollmentStatus(enrollment)).isEqualTo("WITHDRAWN");
        assertThat(creditNotesOf(enrollment)).isEqualTo(2L);
        assertThat(paymentStatusOf(enrollment.june().getId())).isEqualTo("CANCELLED");
        assertThat(paymentStatusOf(enrollment.july().getId())).isEqualTo("CANCELLED");
        invariants.assertAllBillingInvariantsHold();
    }

    private void deliverTwice(WithdrawnEnrollmentFacts facts) {
        for (int delivery = 0; delivery < 2; delivery++) {
            inTransaction(() -> {
                laterCharges.cancelLaterChargesOf(facts);
                return null;
            });
        }
    }

    private String programEnrollmentStatus(Enrollment enrollment) {
        return jdbc.queryForObject("select status from program_enrollment where id = ?", String.class, enrollment.enrollmentId());
    }

    private long creditNotesOf(Enrollment enrollment) {
        return jdbc.queryForObject("select count(*) from credit_note where invoice_id in (?, ?, ?)", Long.class, enrollment.may().getId(), enrollment.june().getId(),
                enrollment.july().getId());
    }

    private long accountEntriesOf(Enrollment enrollment) {
        return jdbc.queryForObject("select count(*) from current_account_entry e join invoice i on i.student_current_account_id = e.student_current_account_id where i.id = ?",
                Long.class, enrollment.may().getId());
    }
}
