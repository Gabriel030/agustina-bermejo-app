package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.billing.pricing.service.MonthlyInstallmentPayerCounter;
import com.red_escuela.backend.enrollment.api.CourseAgreedPricePort;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.testsupport.CourseEditionFixtures;
import com.red_escuela.backend.enrollment.api.CourseAdmissionChargePreviewPort;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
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
import com.red_escuela.backend.academicstructure.service.OfferingListPriceReader;
import com.red_escuela.backend.billing.pricing.service.PriceListingReader;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import com.red_escuela.backend.shared.pricing.OfferingFee;
import com.red_escuela.backend.shared.pricing.OfferingPriceCatalog;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-584")
class CourseInstallmentPriceAtStartIT extends AbstractIntegrationTest {

    private static final LocalDate NO_EDITION = LocalDate.MIN;
    private static final LocalDate PRICE_FROM = LocalDate.of(2030, 4, 7);
    private static final LocalDate START = LocalDate.of(2031, 4, 1);
    private static final LocalDate INCREASE = LocalDate.of(2031, 4, 20);
    private static final YearMonth APRIL = YearMonth.of(2031, 4);

    @Autowired private MonthlyInstallmentRowProcessor rowProcessor;
    @Autowired private FeeSimulationService simulationService;
    @Autowired private CourseAdmissionChargePreviewPort admissionPreview;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PriceListingReader priceListingReader;
    @Autowired private OfferingListPriceReader listPriceReader;
    @Autowired private OfferingPriceCatalog priceCatalog;
    @Autowired private CourseAgreedPricePort agreedPrices;
    @Autowired private MonthlyInstallmentPayerCounter payerCounter;

    private record Enrolled(Long enrollmentId, Long studentId, Long courseId, Long directorId, Long editionId) {
    }

    @Test
    void coursePriceImpactLeavesOutEnrollmentsOfEditionsWithTheirOwnPrice() {
        Enrolled enrolled = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        assertThat(payerCounter.countCourseEnrollmentsPayingMonthlyInstallments(enrolled.courseId(), APRIL)).isEqualTo(1);

        transactionTemplate.executeWithoutResult(tx -> PriceFixtures.persistEditionPriceVersion(enrolled.courseId(), enrolled.editionId(), ars(1200),
                PRICE_FROM, enrolled.directorId()));

        assertThat(payerCounter.countCourseEnrollmentsPayingMonthlyInstallments(enrolled.courseId(), APRIL)).isZero();
        assertThat(payerCounter.countCourseEditionEnrollmentsPayingMonthlyInstallments(enrolled.editionId(), APRIL)).isEqualTo(1);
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

    private Enrolled enroll(LocalDate editionStart, LocalDate priceFrom, PaymentPlanCadence cadence) {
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
            term.setStartDate(LocalDate.of(2031, 1, 1).atStartOfDay());
            term.setEndDate(LocalDate.of(2031, 12, 1).atStartOfDay());
            term.setYear(2031);
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            Course course = new Course();
            course.setName("Curso " + System.nanoTime());
            course.setTerm(term);
            course.setDurationMonths(6);
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            Person director = persistPerson("9" + System.nanoTime());
            PriceFixtures.persistPriceVersion(null, course.getId(), FeeType.MONTHLY_INSTALLMENT, "Cuota", ars(1000), priceFrom, director.getId());
            PaymentPlanOption option = new PaymentPlanOption();
            option.setCourseId(course.getId());
            option.setDescription("Mensual");
            option.setCadence(cadence);
            option.setCreatedByPersonId(director.getId());
            entityManager.persist(option);
            CourseEnrollment enrollment = new CourseEnrollment();
            enrollment.setStudent(student);
            enrollment.setCourse(course);
            enrollment.setStatus(EnrollmentStatus.ENROLLED);
            if (editionStart != NO_EDITION) {
                enrollment.setAcademicOfferingCycleId(persistEdition(course, term, director, editionStart));
            }
            enrollment.setEnrollmentDate(LocalDate.now(MutableClock.INSTANCE).atStartOfDay());
            entityManager.persist(enrollment);
            PaymentPlanSelection selection = new PaymentPlanSelection();
            selection.setCourseEnrollment(enrollment);
            selection.setPaymentPlanOption(option);
            selection.setEffectiveFrom(APRIL.minusMonths(3));
            if (cadence == PaymentPlanCadence.ANNUAL_UPFRONT) {
                selection.setEffectiveFrom(APRIL);
                selection.setScopeMonths(3);
            }
            selection.setCreatedByPersonId(director.getId());
            entityManager.persist(selection);
            return new Enrolled(enrollment.getId(), student.getId(), course.getId(), director.getId(), enrollment.getAcademicOfferingCycleId());
        });
    }

    private Long persistEdition(Course course, Term term, Person creator, LocalDate editionStart) {
        AcademicOfferingCycle edition = CourseEditionFixtures.newEdition(course, term, AcademicOfferingCycleStatus.APPROVED, creator);
        edition.setCoursePeriod(new CourseEditionPeriod(editionStart, null, null, null));
        entityManager.persist(edition);
        return edition.getId();
    }

    private void raisePriceTo1500(Enrolled enrolled, LocalDate from) {
        transactionTemplate.executeWithoutResult(tx -> PriceFixtures.persistPriceVersion(null, enrolled.courseId(), FeeType.MONTHLY_INSTALLMENT,
                "Cuota", ars(1500), from, enrolled.directorId()));
    }

    private Enrolled enrollInAnotherEdition(Enrolled first, LocalDate editionStart) {
        return transactionTemplate.execute(tx -> {
            Course course = entityManager.find(Course.class, first.courseId());
            Person director = entityManager.find(Person.class, first.directorId());
            Student student = new Student();
            student.setPerson(persistPerson("6" + System.nanoTime()));
            student.setInstitution(entityManager.find(Student.class, first.studentId()).getInstitution());
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            CourseEnrollment enrollment = new CourseEnrollment();
            enrollment.setStudent(student);
            enrollment.setCourse(course);
            enrollment.setStatus(EnrollmentStatus.ENROLLED);
            enrollment.setAcademicOfferingCycleId(persistEdition(course, course.getTerm(), director, editionStart));
            enrollment.setEnrollmentDate(LocalDate.now(MutableClock.INSTANCE).atStartOfDay());
            entityManager.persist(enrollment);
            PaymentPlanSelection original = entityManager.createQuery(
                            "select s from PaymentPlanSelection s where s.courseEnrollment.id = :id", PaymentPlanSelection.class)
                    .setParameter("id", first.enrollmentId()).getSingleResult();
            PaymentPlanSelection selection = new PaymentPlanSelection();
            selection.setCourseEnrollment(enrollment);
            selection.setPaymentPlanOption(original.getPaymentPlanOption());
            selection.setEffectiveFrom(original.getEffectiveFrom());
            selection.setCreatedByPersonId(director.getId());
            entityManager.persist(selection);
            return new Enrolled(enrollment.getId(), student.getId(), course.getId(), director.getId(), enrollment.getAcademicOfferingCycleId());
        });
    }

    private void priceEdition(Enrolled enrolled, int amount, LocalDate from) {
        transactionTemplate.executeWithoutResult(tx -> PriceFixtures.persistEditionPriceVersion(enrolled.courseId(), enrolled.editionId(),
                ars(amount), from, enrolled.directorId()));
    }

    private List<String> issuedAmounts(Enrolled enrolled, LocalDate today) {
        MutableClock.INSTANCE.setDate(today);
        var report = rowProcessor.reportCourseEnrollmentIssuance(enrolled.enrollmentId(), YearMonth.from(today), today);
        return report.issuedInvoiceIds().stream().map(id -> transactionTemplate.execute(tx -> invoiceRepository.findById(id).orElseThrow()
                .getAmounts().total().value().amount().stripTrailingZeros().toPlainString())).toList();
    }

    private String admissionAmount(Enrolled enrolled, LocalDate today, LocalDate courseStart) {
        MutableClock.INSTANCE.setDate(today);
        Long newStudentId = transactionTemplate.execute(tx -> {
            Student existing = entityManager.find(Student.class, enrolled.studentId());
            Student student = new Student();
            student.setPerson(persistPerson("7" + System.nanoTime()));
            student.setInstitution(existing.getInstitution());
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            return student.getId();
        });
        return admissionPreview.previewCourseAdmissionCharge(newStudentId, enrolled.courseId(), enrolled.editionId(), courseStart, null).amount()
                .amount().stripTrailingZeros().toPlainString();
    }

    @Test
    void startedCourseKeepsItsInstallmentWhenThePriceGoesUp() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled enrolled = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);

        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 4, 7))).containsExactly("1000");
        raisePriceTo1500(enrolled, INCREASE);

        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 5, 5))).containsExactly("1000");
        assertThat(simulationService.simulateCourseEnrollmentMonth(enrolled.enrollmentId(), APRIL.plusMonths(2), HypotheticalPayment.none())
                .charges()).singleElement().satisfies(charge -> assertThat(charge.simulation().toString()).contains("1000").doesNotContain("1500"));
    }

    @Test
    void courseThatHasNotStartedTakesTheNewPriceAndFreezesItAtItsStart() {
        MutableClock.INSTANCE.setDate(START);
        LocalDate juneStart = LocalDate.of(2031, 6, 1);
        Enrolled enrolled = enroll(juneStart, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        raisePriceTo1500(enrolled, INCREASE);

        assertThat(admissionAmount(enrolled, LocalDate.of(2031, 5, 5), juneStart)).isEqualTo("1500");
        transactionTemplate.executeWithoutResult(tx -> PriceFixtures.persistPriceVersion(null, enrolled.courseId(), FeeType.MONTHLY_INSTALLMENT,
                "Cuota", ars(2000), LocalDate.of(2031, 6, 10), enrolled.directorId()));

        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 7, 5))).containsExactly("1500");
    }

    @Test
    void lateJoinerPaysElapsedAndCurrentMonthsAtTheStartPrice() {
        MutableClock.INSTANCE.setDate(LocalDate.of(2031, 6, 10));
        Enrolled enrolled = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        raisePriceTo1500(enrolled, INCREASE);

        assertThat(admissionAmount(enrolled, LocalDate.of(2031, 6, 10), START)).isEqualTo("3000");
        MutableClock.INSTANCE.setDate(LocalDate.of(2031, 6, 10));
        var elapsed = rowProcessor.reportCourseEnrollmentIssuance(enrolled.enrollmentId(), APRIL, LocalDate.of(2031, 6, 10));
        assertThat(elapsed.issuedInvoiceIds()).singleElement().satisfies(id -> transactionTemplate.executeWithoutResult(tx ->
                assertThat(invoiceRepository.findById(id).orElseThrow().getAmounts().total().value().amount()).isEqualByComparingTo("1000")));
        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 6, 10))).containsExactly("1000");
    }

    @Test
    void upfrontPaymentOfAStartedCourseUsesTheStartPrice() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled enrolled = enroll(START, PRICE_FROM, PaymentPlanCadence.ANNUAL_UPFRONT);
        raisePriceTo1500(enrolled, INCREASE);

        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 5, 5))).containsExactly("1000", "1000", "1000");
    }

    @Test
    void courseLoadedAfterItsStartUsesItsOldestPrice() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled enrolled = enroll(LocalDate.of(2031, 3, 1), START, PaymentPlanCadence.MONTHLY);
        raisePriceTo1500(enrolled, INCREASE);

        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 5, 5))).containsExactly("1000");
    }

    @Test
    void courseWithoutEditionOrStartDateChargesTheCurrentPrice() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled withoutEdition = enroll(NO_EDITION, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        Enrolled withoutStartDate = enroll(null, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        raisePriceTo1500(withoutEdition, INCREASE);
        raisePriceTo1500(withoutStartDate, INCREASE);

        assertThat(issuedAmounts(withoutEdition, LocalDate.of(2031, 5, 5))).containsExactly("1500");
        assertThat(issuedAmounts(withoutStartDate, LocalDate.of(2031, 5, 5))).containsExactly("1500");
    }

    @Test
    void editionWithItsOwnPriceChargesItInsteadOfTheCoursePrice() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled enrolled = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        priceEdition(enrolled, 1200, PRICE_FROM);

        assertThat(admissionAmount(enrolled, LocalDate.of(2031, 4, 7), START)).isEqualTo("1200");
        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 4, 7))).containsExactly("1200");
        priceEdition(enrolled, 1700, INCREASE);

        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 5, 5))).containsExactly("1200");
    }

    @Test
    void twoEditionsOfTheSameCourseChargeTheirOwnPricesAndAThirdChargesTheCoursePrice() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled first = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        Enrolled second = enrollInAnotherEdition(first, LocalDate.of(2031, 4, 2));
        Enrolled unpriced = enrollInAnotherEdition(first, LocalDate.of(2031, 4, 3));
        priceEdition(first, 1200, PRICE_FROM);
        priceEdition(second, 1300, PRICE_FROM);

        assertThat(issuedAmounts(first, LocalDate.of(2031, 5, 5))).containsExactly("1200");
        assertThat(issuedAmounts(second, LocalDate.of(2031, 5, 5))).containsExactly("1300");
        assertThat(issuedAmounts(unpriced, LocalDate.of(2031, 5, 5))).containsExactly("1000");
    }

    @Test
    void editionPriceScheduledAfterTheIssuingDateLeavesTheCoursePrice() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled enrolled = enroll(LocalDate.of(2031, 6, 1), PRICE_FROM, PaymentPlanCadence.MONTHLY);
        priceEdition(enrolled, 1200, LocalDate.of(2031, 5, 20));

        assertThat(admissionAmount(enrolled, LocalDate.of(2031, 5, 5), LocalDate.of(2031, 6, 1))).isEqualTo("1000");
    }

    @Test
    void editionPriceIsNeverShownOrEditedAsTheCoursePrice() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled enrolled = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        priceEdition(enrolled, 1200, LocalDate.of(2031, 3, 1));

        assertThat(listPriceReader.findCourseTuition(enrolled.courseId())).contains(ars(1000));
        assertThat(listPriceReader.findCourseTuitions(List.of(enrolled.courseId()))).containsEntry(enrolled.courseId(), ars(1000));
        assertThat(priceListingReader.listPrices(null, enrolled.courseId())).singleElement()
                .satisfies(price -> assertThat(price.currentVersion().baseAmount().value()).isEqualTo(ars(1000)));
        assertThat(priceListingReader.listPrices(null, null)).filteredOn(price -> enrolled.courseId().equals(price.courseId())).hasSize(1);

        priceCatalog.registerHistoricalOfferingPrice(OfferingReference.ofCourse(enrolled.courseId()), OfferingFee.MONTHLY_INSTALLMENT,
                ars(1100), enrolled.directorId());

        assertThat(listPriceReader.findCourseTuition(enrolled.courseId())).contains(ars(1100));
        assertThat(issuedAmounts(enrolled, LocalDate.of(2031, 4, 7))).containsExactly("1200");
    }

    @Test
    void databaseRejectsASecondPriceForAnEditionOrAPriceUnderAnotherCourse() {
        MutableClock.INSTANCE.setDate(START);
        Enrolled first = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        Enrolled other = enroll(START, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        priceEdition(first, 1200, PRICE_FROM);

        assertThatThrownBy(() -> insertBareEditionPrice(first.courseId(), first.editionId())).hasMessageContaining("uk_price_edition_fee");
        assertThatThrownBy(() -> insertBareEditionPrice(first.courseId(), other.editionId())).hasMessageContaining("fk_price_academic_offering_cycle");
    }

    @Test
    void installmentsKeepTheAgreedPriceWhetherThePriceGoesUpOrDown() {
        MutableClock.INSTANCE.setDate(START);
        LocalDate juneStart = LocalDate.of(2031, 6, 1);
        Enrolled agreed = enroll(juneStart, PRICE_FROM, PaymentPlanCadence.MONTHLY);
        Enrolled notAgreed = enrollInAnotherEdition(agreed, juneStart);
        agreePriceInForce(agreed, juneStart);
        raisePriceTo1500(agreed, INCREASE);
        priceEdition(agreed, 800, LocalDate.of(2031, 5, 1));

        assertThat(issuedAmounts(agreed, LocalDate.of(2031, 7, 5))).containsExactly("1000");
        assertThat(issuedAmounts(notAgreed, LocalDate.of(2031, 7, 5))).containsExactly("1500");
    }

    private void agreePriceInForce(Enrolled enrolled, LocalDate courseStart) {
        transactionTemplate.executeWithoutResult(tx -> entityManager.find(CourseEnrollment.class, enrolled.enrollmentId())
                .agreePriceVersion(agreedPrices.findCoursePriceVersionIdChargedNow(enrolled.courseId(), enrolled.editionId(), courseStart).orElseThrow()));
    }

    private void insertBareEditionPrice(Long courseId, Long editionId) {
        jdbcTemplate.update("insert into price (course_id, academic_offering_cycle_id, fee_type, currency, description) values (?, ?, 'MONTHLY_INSTALLMENT', 'ARS', 'x')",
                courseId, editionId);
    }
}
