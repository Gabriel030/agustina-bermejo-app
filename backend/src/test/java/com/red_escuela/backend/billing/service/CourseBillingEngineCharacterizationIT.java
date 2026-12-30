package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.account.repository.StudentCurrentAccountRepository;
import com.red_escuela.backend.billing.dto.CreateAdHocInvoiceRequest;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.shared.domain.CurrencyMismatchException;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.run.service.CreateAdHocInvoiceForCourseEnrollmentTransaction;
import com.red_escuela.backend.billing.simulation.domain.HypotheticalPayment;
import com.red_escuela.backend.billing.simulation.service.FeeSimulationService;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.billing.support.PriceFixtures;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-009")
class CourseBillingEngineCharacterizationIT extends AbstractIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2031, 4, 7);
    private static final YearMonth APRIL = YearMonth.of(2031, 4);

    @Autowired private MonthlyInstallmentRowProcessor rowProcessor;
    @Autowired private FeeSimulationService simulationService;
    @Autowired private CreateAdHocInvoiceForCourseEnrollmentTransaction adHocTransaction;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private StudentCurrentAccountRepository accountRepository;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private EntityManager entityManager;

    private record Enrolled(Long enrollmentId, Long studentId, Long courseId, Long selectionId) {
    }

    private Person persistPerson(String dni) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Persona");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        return person;
    }

    private Enrolled enroll(LocalDate termStart, LocalDate termEnd, Integer durationMonths, EnrollmentStatus status) {
        return transactionTemplate.execute(tx -> {
            Institution institution = new Institution();
            institution.setName("Instituto " + System.nanoTime());
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(persistPerson("8" + System.nanoTime()));
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            Term term = TermFixtures.newTerm();
            term.setStartDate(termStart.atStartOfDay());
            term.setEndDate(termEnd.atStartOfDay());
            term.setYear(termStart.getYear());
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            Course course = new Course();
            course.setName("Curso " + System.nanoTime());
            course.setTerm(term);
            course.setDurationMonths(durationMonths);
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            Person director = persistPerson("9" + System.nanoTime());
            PriceFixtures.persistPriceVersion(null, course.getId(), FeeType.MONTHLY_INSTALLMENT, "Cuota", ars(1000), TODAY.minusYears(1), director.getId());
            PaymentPlanOption option = new PaymentPlanOption();
            option.setCourseId(course.getId());
            option.setDescription("Mensual");
            option.setCadence(PaymentPlanCadence.MONTHLY);
            option.setCreatedByPersonId(director.getId());
            entityManager.persist(option);
            CourseEnrollment enrollment = new CourseEnrollment();
            enrollment.setStudent(student);
            enrollment.setCourse(course);
            enrollment.setStatus(status);
            enrollment.setEnrollmentDate(TODAY.atStartOfDay());
            entityManager.persist(enrollment);
            PaymentPlanSelection selection = new PaymentPlanSelection();
            selection.setCourseEnrollment(enrollment);
            selection.setPaymentPlanOption(option);
            selection.setEffectiveFrom(APRIL.minusMonths(3));
            selection.setCreatedByPersonId(director.getId());
            entityManager.persist(selection);
            return new Enrolled(enrollment.getId(), student.getId(), course.getId(), selection.getId());
        });
    }

    private Enrolled enrolledInRunningCourse() {
        MutableClock.INSTANCE.setDate(TODAY);
        return enroll(LocalDate.of(2031, 3, 15), LocalDate.of(2031, 5, 3), 3, EnrollmentStatus.ENROLLED);
    }

    private Invoice loadedInvoice(Long invoiceId) {
        return transactionTemplate.execute(tx -> {
            Invoice invoice = invoiceRepository.findById(invoiceId).orElseThrow();
            invoice.getPrimaryLine().getChargeKey();
            return invoice;
        });
    }

    @Test
    void courseInstallmentKeepsAmountDueDatePeriodAndOwners() {
        Enrolled enrolled = enrolledInRunningCourse();

        var preview = rowProcessor.previewCourseEnrollmentIssuance(enrolled.enrollmentId(), APRIL, TODAY, TODAY);
        var simulation = simulationService.simulateCourseEnrollmentMonth(enrolled.enrollmentId(), APRIL, HypotheticalPayment.none());
        var report = rowProcessor.reportCourseEnrollmentIssuance(enrolled.enrollmentId(), APRIL, TODAY);

        assertThat(report.issuedInvoiceIds()).hasSize(1);
        transactionTemplate.executeWithoutResult(tx -> {
            Invoice invoice = invoiceRepository.findById(report.issuedInvoiceIds().getFirst()).orElseThrow();
            assertThat(accountRepository.findById(invoice.getStudentCurrentAccountId()).orElseThrow().getStudentId()).isEqualTo(enrolled.studentId());
            assertThat(invoice.findCourseEnrollmentId()).contains(enrolled.enrollmentId());
            assertThat(invoice.getFeeType()).isEqualTo(FeeType.MONTHLY_INSTALLMENT);
            assertThat(invoice.getPeriod()).isEqualTo(APRIL);
            assertThat(invoice.getDueDate()).isEqualTo(preview.wouldBeIssued().getFirst().dueDate());
            assertThat(invoice.getDueDate()).isEqualTo(LocalDate.of(2031, 4, 17));
            assertThat(invoice.getPrimaryLine().getChargeKey()).contains(String.valueOf(enrolled.enrollmentId()));
        });
        assertThat(preview.wouldBeIssued()).singleElement().satisfies(charge -> assertThat(charge.total().value().amount()).isEqualByComparingTo("1000"));
        assertThat(simulation.charges()).singleElement().satisfies(charge -> {
            assertThat(charge.dueDate()).isEqualTo(LocalDate.of(2031, 4, 11));
            assertThat(charge.simulation().toString()).contains("1000");
        });

        var repeated = rowProcessor.reportCourseEnrollmentIssuance(enrolled.enrollmentId(), APRIL, TODAY);
        assertThat(repeated.issuedInvoiceIds()).isEmpty();
    }

    @Test
    void courseTermLimitsAreInclusiveByMonth() {
        Enrolled enrolled = enrolledInRunningCourse();

        assertThat(plannedPeriods(enrolled, APRIL.minusMonths(1))).containsExactly(APRIL.minusMonths(1));
        assertThat(plannedPeriods(enrolled, APRIL.plusMonths(1))).containsExactly(APRIL.plusMonths(1));
        assertThat(plannedPeriods(enrolled, APRIL.minusMonths(2))).isEmpty();
        assertThat(plannedPeriods(enrolled, APRIL.plusMonths(2))).isEmpty();
    }

    private java.util.List<YearMonth> plannedPeriods(Enrolled enrolled, YearMonth month) {
        var report = rowProcessor.reportCourseEnrollmentIssuance(enrolled.enrollmentId(), month, TODAY);
        return report.issuedInvoiceIds().stream().map(id -> loadedInvoice(id).getPeriod()).toList();
    }

    @Test
    void courseDurationCapsTheNumberOfInstallments() {
        MutableClock.INSTANCE.setDate(TODAY);
        Enrolled enrolled = enroll(LocalDate.of(2031, 3, 1), LocalDate.of(2031, 12, 1), 1, EnrollmentStatus.ENROLLED);

        assertThat(plannedPeriods(enrolled, APRIL)).containsExactly(APRIL);
        assertThat(plannedPeriods(enrolled, APRIL.plusMonths(1))).isEmpty();
    }

    @Test
    void courseEnrollmentThatIsNotEnrolledIsNotBilled() {
        MutableClock.INSTANCE.setDate(TODAY);
        Enrolled enrolled = enroll(LocalDate.of(2031, 3, 1), LocalDate.of(2031, 12, 1), 3, EnrollmentStatus.WITHDRAWN);

        assertThat(plannedPeriods(enrolled, APRIL)).isEmpty();
    }

    @Test
    void adHocCourseInvoiceKeepsOwnerAmountDueDateAndRejectsForeignCurrency() {
        Enrolled enrolled = enrolledInRunningCourse();
        LocalDate dueDate = LocalDate.of(2031, 4, 20);

        Long invoiceId = transactionTemplate.execute(tx -> adHocTransaction.create(enrolled.enrollmentId(),
                new CreateAdHocInvoiceRequest(FeeType.ADMINISTRATIVE_FEE, Money.of(new BigDecimal("250"), Currency.ARS), dueDate, "Constancia", null, null),
                "ad-hoc-" + enrolled.enrollmentId()).invoice().getId());

        transactionTemplate.executeWithoutResult(tx -> {
            Invoice invoice = invoiceRepository.findById(invoiceId).orElseThrow();
            assertThat(accountRepository.findById(invoice.getStudentCurrentAccountId()).orElseThrow().getStudentId()).isEqualTo(enrolled.studentId());
            assertThat(invoice.findCourseEnrollmentId()).contains(enrolled.enrollmentId());
            assertThat(invoice.getDueDate()).isEqualTo(dueDate);
            assertThat(invoice.getPeriod()).isEqualTo(APRIL);
            assertThat(invoice.getAmounts().total().value().amount()).isEqualByComparingTo("250");
        });
        assertThatThrownBy(() -> adHocTransaction.create(enrolled.enrollmentId(),
                new CreateAdHocInvoiceRequest(FeeType.ADMINISTRATIVE_FEE, Money.of(new BigDecimal("250"), Currency.USD), dueDate, "Constancia", null, null),
                "ad-hoc-usd-" + enrolled.enrollmentId())).isInstanceOf(CurrencyMismatchException.class);
    }
}
