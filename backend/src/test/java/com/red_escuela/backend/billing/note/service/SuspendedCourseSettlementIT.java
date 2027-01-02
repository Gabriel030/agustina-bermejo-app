package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.billing.invariant.BillingInvariantChecker;
import com.red_escuela.backend.billing.support.PriceFixtures;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDraftHeader;
import com.red_escuela.backend.billing.invoice.domain.InvoiceFactory;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLineDraft;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.invoice.domain.StudentSnapshot;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static com.red_escuela.backend.billing.account.domain.AccountTestData.ars;
import static com.red_escuela.backend.billing.invoice.domain.InvoiceTestData.ACTOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SuspendedCourseSettlementIT extends AbstractInvoiceCancellationIT {
    private static final LocalDate SUSPENSION_DAY = LocalDate.of(2027, 5, 10);

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private CourseEnrollmentRepository courseEnrollmentRepository;
    @Autowired
    private CourseEnrollmentApplicationRepository applicationRepository;

    private record Edition(Course course, Long cycleId) {
    }

    private final Map<Long, Long> priceVersions = new HashMap<>();

    private Long newMonthlyPriceVersion(Long courseId) {
        return PriceFixtures.persistPriceVersion(null, courseId, FeeType.MONTHLY_INSTALLMENT, "Curso", ars("80000.00").value(),
                LocalDate.of(2000, 1, 1), newPersonId());
    }

    private Edition approvedEdition() {
        return inTransaction(() -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            var term = fixtures.term(2027);
            Course course = fixtures.course(term);
            AcademicOfferingCycle cycle = fixtures.courseCycle(course, term, AcademicOfferingCycleStatus.APPROVED);
            cycle.setCoursePeriod(new CourseEditionPeriod(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 11, 30), null, null));
            entityManager.flush();
            return new Edition(course, cycle.getId());
        });
    }

    private CourseEnrollment enroll(Edition edition, EnrollmentStatus enrollmentStatus) {
        Long studentId = newStudentId();
        return inTransaction(() -> {
            CourseEnrollment enrollment = new CourseEnrollment();
            enrollment.setStudent(studentRepository.findById(studentId).orElseThrow());
            enrollment.setCourse(edition.course());
            enrollment.setAcademicOfferingCycleId(edition.cycleId());
            enrollment.setStatus(enrollmentStatus);
            enrollment.setEnrollmentDate(LocalDateTime.of(2027, 3, 1, 10, 0));
            return courseEnrollmentRepository.save(enrollment);
        });
    }

    private Long installmentsInvoice(CourseEnrollment enrollment, Long accountId, YearMonth from, int months) {
        return installmentsInvoice(enrollment.getStudent().getId(), enrollment.courseId(), enrollment.getId(), accountId, from, months);
    }

    private Long installmentsInvoice(Long studentId, Long courseId, Long courseEnrollmentId, Long accountId, YearMonth from, int months) {
        Long priceVersionId = priceVersions.computeIfAbsent(courseId, this::newMonthlyPriceVersion);
        String chargeKeyPrefix = courseEnrollmentId == null ? "ADM:" + studentId + ":" + courseId : "CE:" + courseEnrollmentId;
        return inTransaction(() -> {
            Person person = studentRepository.findById(studentId).orElseThrow().getPerson();
            StudentSnapshot snapshot = new StudentSnapshot(person.getName() + " " + person.getLastname(), person.getDni(), "Calle 1");
            InvoiceDraftHeader header = new InvoiceDraftHeader(accountId, Currency.ARS, InvoiceDocumentType.INVOICE, InvoiceType.ANNUAL_UPFRONT,
                    InvoiceIssuingReason.MONTHLY_RUN, null);
            List<InvoiceLineDraft> lines = IntStream.range(0, months).mapToObj(from::plusMonths)
                    .map(period -> new InvoiceLineDraft(FeeType.MONTHLY_INSTALLMENT, "Cuota " + period, period, null, courseEnrollmentId, null, null,
                            priceVersionId, chargeKeyPrefix + ":" + period, ars("80000.00")))
                    .toList();
            Invoice draft = InvoiceFactory.createAnnualUpfrontInvoiceDraft(header, lines, Map.of(), ACTOR);
            draft.issueInvoice(numberGenerator.nextInvoiceNumber(InvoiceDocumentType.INVOICE), LocalDate.of(2027, 4, 1), LocalDate.of(2027, 6, 10), snapshot, ACTOR);
            Invoice saved = invoiceRepository.save(draft);
            service.recordInvoiceIssuedDebit(service.lockStudentCurrentAccount(accountId), saved, LocalDate.of(2027, 4, 1));
            return saved.getId();
        });
    }

    private Long admissionApplication(Edition edition, Long studentId, CourseEnrollment reservation, List<Long> invoiceIds) {
        return inTransaction(() -> {
            CourseEnrollmentApplication application = new CourseEnrollmentApplication();
            application.setStudent(studentRepository.findById(studentId).orElseThrow());
            application.setCourse(edition.course());
            application.setAcademicOfferingCycleId(edition.cycleId());
            application.setCourseEnrollment(reservation);
            application.getAdmissionInvoiceIds().addAll(invoiceIds);
            application.setInvoiceId(invoiceIds.getLast());
            return applicationRepository.save(application).getId();
        });
    }

    private record AdmissionCharges(Long prepaid, Long paidTaught, Long taught, Long untaught) {
    }

    private AdmissionCharges admissionCharges(Edition edition, Long studentId) {
        Long accountId = newAccountId(studentId, Currency.ARS);
        Long courseId = edition.course().getId();
        Long prepaid = installmentsInvoice(studentId, courseId, null, accountId, YearMonth.of(2027, 8), 3);
        Long paidTaught = installmentsInvoice(studentId, courseId, null, accountId, YearMonth.of(2027, 4), 1);
        payAccount(accountId, "320000.00", LocalDate.of(2027, 4, 5));
        Long taught = installmentsInvoice(studentId, courseId, null, accountId, YearMonth.of(2027, 5), 1);
        Long untaught = installmentsInvoice(studentId, courseId, null, accountId, YearMonth.of(2027, 6), 1);
        return new AdmissionCharges(prepaid, paidTaught, taught, untaught);
    }

    private void assertSettlesAdmissionCharges(Edition edition, AdmissionCharges charges) throws Exception {
        preview(edition, "DIRECTOR").andExpect(status().isOk())
                .andExpect(jsonPath("$.installmentsToCancel").value(2))
                .andExpect(jsonPath("$.amountToCancel.amount").value(160000.00))
                .andExpect(jsonPath("$.studentsWithCredit").value(1))
                .andExpect(jsonPath("$.amountToCredit.amount").value(320000.00));

        suspend(edition, "DIRECTOR").andExpect(status().isOk());

        assertThat(paymentStatusOf(charges.untaught())).isEqualTo("CANCELLED");
        assertThat(paymentStatusOf(charges.taught())).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("select sum(free_credit_amount) from credit_note where invoice_id in (?, ?)", BigDecimal.class,
                charges.prepaid(), charges.paidTaught())).isEqualByComparingTo("320000.00");
    }

    private ResultActions preview(Edition edition, String role) throws Exception {
        return mockMvc.perform(get("/academic-offering-cycles/{id}/suspension-preview", edition.cycleId())
                .header("Authorization", "Bearer " + newStaff(role).token()));
    }

    private ResultActions suspend(Edition edition, String role) throws Exception {
        return mockMvc.perform(post("/academic-offering-cycles/{id}/suspend", edition.cycleId())
                .header("Authorization", "Bearer " + newStaff(role).token())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Sin docente de reemplazo\"}"));
    }

    private String cycleStatusOf(Edition edition) {
        return jdbc.queryForObject("select status from academic_offering_cycle where id = ?", String.class, edition.cycleId());
    }

    private String enrollmentStatusOf(CourseEnrollment enrollment) {
        return jdbc.queryForObject("select status from course_enrollment where id = ?", String.class, enrollment.getId());
    }

    @Test
    @Tag("D-142")
    void suspensionCancelsUntaughtInstallmentsAndLeavesPrepaidMonthsAsAccountCreditOnlyOnce() throws Exception {
        MutableClock.INSTANCE.setDate(SUSPENSION_DAY);
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        Edition edition = approvedEdition();
        CourseEnrollment enrolled = enroll(edition, EnrollmentStatus.ENROLLED);
        CourseEnrollment waitlisted = enroll(edition, EnrollmentStatus.WAITLISTED);
        Long accountId = newAccountId(enrolled.getStudent().getId(), Currency.ARS);
        Long prepaid = installmentsInvoice(enrolled, accountId, YearMonth.of(2027, 8), 3);
        payAccount(accountId, "240000.00", LocalDate.of(2027, 4, 5));
        Long taught = installmentsInvoice(enrolled, accountId, YearMonth.of(2027, 5), 1);
        Long untaught = installmentsInvoice(enrolled, accountId, YearMonth.of(2027, 6), 1);

        preview(edition, "DIRECTOR").andExpect(status().isOk())
                .andExpect(jsonPath("$.enrolledStudents").value(1))
                .andExpect(jsonPath("$.waitlistedStudents").value(1))
                .andExpect(jsonPath("$.installmentsToCancel").value(1))
                .andExpect(jsonPath("$.amountToCancel.amount").value(80000.00))
                .andExpect(jsonPath("$.studentsWithCredit").value(1))
                .andExpect(jsonPath("$.amountToCredit.amount").value(240000.00));
        assertThat(paymentStatusOf(untaught)).isNotEqualTo("CANCELLED");

        suspend(edition, "DIRECTOR").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("SUSPENDED"));
        suspend(edition, "DIRECTOR").andExpect(status().isOk());

        assertThat(cycleStatusOf(edition)).isEqualTo("SUSPENDED");
        assertThat(enrollmentStatusOf(enrolled)).isEqualTo("WITHDRAWN");
        assertThat(enrollmentStatusOf(waitlisted)).isEqualTo("WITHDRAWN");
        assertThat(paymentStatusOf(untaught)).isEqualTo("CANCELLED");
        assertThat(paymentStatusOf(taught)).isEqualTo("PAID");
        assertThat(creditNoteCountOf(taught)).isZero();
        assertThat(creditNoteCountOf(prepaid)).isOne();
        assertThat(jdbc.queryForMap("select reason, free_credit_amount, authorization_request_id from credit_note where invoice_id = ?", prepaid))
                .containsEntry("reason", "COURSE_SUSPENDED").containsEntry("authorization_request_id", null)
                .extractingByKey("free_credit_amount").asString().startsWith("240000");
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'COURSE_SUSPENDED' and entity_id = ?", Long.class, edition.cycleId())).isOne();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("D-311")
    void anUntaughtInstallmentUnderReviewBlocksTheSuspension() throws Exception {
        MutableClock.INSTANCE.setDate(SUSPENSION_DAY);
        Edition edition = approvedEdition();
        CourseEnrollment enrolled = enroll(edition, EnrollmentStatus.ENROLLED);
        Long accountId = newAccountId(enrolled.getStudent().getId(), Currency.ARS);
        Long untaught = installmentsInvoice(enrolled, accountId, YearMonth.of(2027, 6), 1);
        inTransaction(() -> {
            invoiceRepository.findById(untaught).orElseThrow().markPaymentUnderReview(SUSPENSION_DAY.minusDays(1), ACTOR, "Comprobante subido");
            return null;
        });

        preview(edition, "DIRECTOR").andExpect(jsonPath("$.blockedInvoices").value(1));
        suspend(edition, "DIRECTOR").andExpect(status().isConflict());

        assertThat(cycleStatusOf(edition)).isEqualTo("APPROVED");
        assertThat(enrollmentStatusOf(enrolled)).isEqualTo("ENROLLED");
    }

    @Test
    @Tag("D-142")
    void suspensionSettlesInvoicesOfReservedSeatThatAreNotLinkedToTheEnrollmentYet() throws Exception {
        MutableClock.INSTANCE.setDate(SUSPENSION_DAY);
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        Edition edition = approvedEdition();
        CourseEnrollment reserved = enroll(edition, EnrollmentStatus.WAITLISTED);
        inTransaction(() -> {
            courseEnrollmentRepository.findById(reserved.getId()).orElseThrow().holdSeatUntil(SUSPENSION_DAY.plusDays(2).atStartOfDay());
            return null;
        });
        Long studentId = reserved.getStudent().getId();
        AdmissionCharges charges = admissionCharges(edition, studentId);
        admissionApplication(edition, studentId, reserved, List.of(charges.prepaid(), charges.paidTaught(), charges.taught(), charges.untaught()));

        assertSettlesAdmissionCharges(edition, charges);

        assertThat(enrollmentStatusOf(reserved)).isEqualTo("WITHDRAWN");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("D-142")
    void suspensionSettlesInvoicesOfSelfServiceApplicationWithoutEnrollment() throws Exception {
        MutableClock.INSTANCE.setDate(SUSPENSION_DAY);
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        Edition edition = approvedEdition();
        Long studentId = newStudentId();
        AdmissionCharges charges = admissionCharges(edition, studentId);
        Long applicationId = admissionApplication(edition, studentId, null, List.of(charges.prepaid(), charges.paidTaught(), charges.taught(), charges.untaught()));

        assertSettlesAdmissionCharges(edition, charges);

        assertThat(jdbc.queryForObject("select cancelled_at is not null from course_enrollment_application where id = ?", Boolean.class, applicationId))
                .isTrue();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void preceptorCannotSuspendNorSeeThePreview() throws Exception {
        Edition edition = approvedEdition();

        preview(edition, "PRECEPTOR").andExpect(status().isForbidden());
        suspend(edition, "PRECEPTOR").andExpect(status().isForbidden());

        assertThat(cycleStatusOf(edition)).isEqualTo("APPROVED");
    }
}
