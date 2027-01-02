package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.billing.entity.PaymentPlanCadence;
import com.red_escuela.backend.billing.entity.PaymentPlanOption;
import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.operation.PaymentVerification;
import com.red_escuela.backend.billing.support.PriceFixtures;
import com.red_escuela.backend.billing.usecase.paymentreceipt.ApprovePaymentReceiptUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.RejectPaymentReceiptUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.dto.CourseAdmissionPreviewResponse;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.CourseEditionFixtures;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.billing.payment.dto.RegisterCashPaymentRequest;
import com.red_escuela.backend.billing.payment.usecase.RegisterCashPaymentUseCase;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.payment.usecase.PreviewCashPaymentUseCase;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.billing.service.MonthlyInstallmentRowProcessor;
import com.red_escuela.backend.enrollment.api.CourseAdmissionReceiptSubmissionPort;
import com.red_escuela.backend.enrollment.dto.CourseTransferReceiptForm;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;
import static com.red_escuela.backend.billing.support.TransferReceiptFixtures.newIdempotencyKey;
import static com.red_escuela.backend.billing.support.TransferReceiptFixtures.signedInAs;
import static com.red_escuela.backend.billing.support.TransferReceiptFixtures.transferReceiptOf;
import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-583")
class CourseLateEntryAdmissionIT extends AbstractIntegrationTest {
    private static final LocalDate START = LocalDate.of(2030, 11, 15);
    private static final LocalDate LATE_ENTRY_DAY = LocalDate.of(2031, 1, 10);
    private static final List<YearMonth> CHARGED_MONTHS = List.of(YearMonth.of(2030, 11), YearMonth.of(2030, 12), YearMonth.of(2031, 1));

    @Autowired private CourseEnrollmentApplicationService applicationService;
    @Autowired private CourseAdmissionPreviewService previewService;
    @Autowired private CourseEnrollmentRepository courseEnrollmentRepository;
    @Autowired private ApprovePaymentReceiptUseCase approvePaymentReceiptUseCase;
    @Autowired private RejectPaymentReceiptUseCase rejectPaymentReceiptUseCase;
    @Autowired private RoleRepository roleRepository;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private CourseEnrollmentService courseEnrollmentService;
    @Autowired private CourseSeatHolds seatHolds;
    @Autowired private CourseEnrollmentWaitlistExpiryJob expiryJob;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PreviewCashPaymentUseCase previewCashPaymentUseCase;
    @Autowired private RegisterCashPaymentUseCase registerCashPaymentUseCase;
    @Autowired private MonthlyInstallmentRowProcessor rowProcessor;
    @Autowired private CourseAdmissionReceiptSubmissionPort receiptSubmissionPort;

    private record LateCourse(Long courseId, Long editionId) {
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

    private Person persistAdministrative() {
        return transactionTemplate.execute(status -> {
            Person person = persistPerson("ADM" + System.nanoTime());
            person.getRoles().add(roleRepository.findByName("ADMINISTRATIVO").orElseThrow());
            return person;
        });
    }

    private Student persistStudent() {
        return transactionTemplate.execute(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto " + System.nanoTime());
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(persistPerson("7" + System.nanoTime()));
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            return student;
        });
    }

    private LateCourse persistStartedCourse(int durationMonths) {
        return persistStartedCourse(durationMonths, 20);
    }

    private LateCourse persistStartedCourse(int durationMonths, int capacity) {
        return transactionTemplate.execute(status -> {
            Term term = TermFixtures.newTerm();
            term.setStartDate(LocalDate.of(2030, 3, 1).atStartOfDay());
            term.setEndDate(LocalDate.of(2031, 12, 1).atStartOfDay());
            term.setYear(2030);
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            Course course = new Course();
            course.setVisibleInCatalog(true);
            course.setName("Curso " + System.nanoTime());
            course.setTerm(term);
            course.setCapacity(capacity);
            course.setDurationMonths(durationMonths);
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            Person director = persistPerson("DIR" + System.nanoTime());
            PriceFixtures.persistPriceVersion(null, course.getId(), FeeType.MONTHLY_INSTALLMENT, "Cuota", ars(BigDecimal.valueOf(15000)),
                    START.minusMonths(2), director.getId());
            AcademicOfferingCycle edition = CourseEditionFixtures.newEdition(course, term, AcademicOfferingCycleStatus.APPROVED, director);
            edition.setCoursePeriod(new CourseEditionPeriod(START, null, null, null));
            edition.setCapacity(capacity);
            entityManager.persist(edition);
            return new LateCourse(course.getId(), edition.getId());
        });
    }

    private CourseEnrollmentApplication request(Student student, LateCourse course, long declared) {
        return applicationService.requestWithPayment(signedInAs(student),
                new CreateCourseEnrollmentRequest(course.courseId(), null, course.editionId()), transferReceiptOf(declared), newIdempotencyKey());
    }

    private List<Long> invoicesOf(CourseEnrollmentApplication application) {
        return jdbc.queryForList("select invoice_id from course_enrollment_application_invoice where application_id = ? order by invoice_id",
                Long.class, application.getId());
    }

    private List<String> columnOf(List<Long> invoiceIds, String column) {
        return invoiceIds.stream().map(id -> jdbc.queryForObject("select " + column + " from invoice where id = ?", String.class, id)).toList();
    }

    @Test
    void aStudentWhoJoinsAStartedCoursePaysTheElapsedMonthsAndTheCurrentOneBeforeBeingEnrolled() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        Student student = persistStudent();
        LateCourse course = persistStartedCourse(6);
        Person admin = persistAdministrative();

        CourseAdmissionPreviewResponse preview = previewService.previewAdmissionCharge(student.getId(), course.courseId(), course.editionId());
        CourseEnrollmentApplication application = request(student, course, 45000);
        List<Long> invoiceIds = invoicesOf(application);

        assertThat(preview.amount()).isEqualTo(ars(BigDecimal.valueOf(45000)));
        assertThat(preview.installmentPeriods()).containsExactlyElementsOf(CHARGED_MONTHS.stream().map(YearMonth::toString).toList());
        assertThat(invoiceIds).hasSize(3);
        assertThat(courseEnrollmentRepository.findByStudentId(student.getId())).isEmpty();

        approvePaymentReceiptUseCase.approve(application.getPaymentReceiptId(), admin.getId(), PaymentVerification.none());

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(courseEnrollmentRepository.findByStudentId(student.getId())).hasSize(1));
        Long enrollmentId = courseEnrollmentRepository.findByStudentId(student.getId()).getFirst().getId();
        assertThat(columnOf(invoiceIds, "payment_status")).containsOnly("PAID");
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(invoiceIds).allSatisfy(id -> assertThat(jdbc.queryForList(
                "select course_enrollment_id from invoice_line where invoice_id = ?", Long.class, id)).containsOnly(enrollmentId)));
    }

    @Test
    void rejectingTheReceiptCancelsEveryMonthAndTheRequest() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        Student student = persistStudent();
        LateCourse course = persistStartedCourse(6);
        Person admin = persistAdministrative();
        CourseEnrollmentApplication application = request(student, course, 45000);
        List<Long> invoiceIds = invoicesOf(application);

        rejectPaymentReceiptUseCase.reject(application.getPaymentReceiptId(), "Comprobante ilegible", admin.getId());

        assertThat(columnOf(invoiceIds, "payment_status")).containsOnly("CANCELLED");
        assertThat(jdbc.queryForObject("select cancelled_at is not null from course_enrollment_application where id = ?", Boolean.class,
                application.getId())).isTrue();
        assertThat(courseEnrollmentRepository.findByStudentId(student.getId())).isEmpty();
    }

    private CourseEnrollment enrollByStaff(Student student, LateCourse course) {
        return applicationService.enrollByStaff(student.getId(),
                new CreateCourseEnrollmentRequest(course.courseId(), null, course.editionId()));
    }

    private CourseEnrollment reload(CourseEnrollment enrollment) {
        return courseEnrollmentRepository.findById(enrollment.getId()).orElseThrow();
    }

    private List<Long> heldInvoicesOf(CourseEnrollment enrollment) {
        return jdbc.queryForList("select i.invoice_id from course_enrollment_application_invoice i join course_enrollment_application a on a.id = i.application_id where a.course_enrollment_id = ? order by i.invoice_id",
                Long.class, enrollment.getId());
    }

    private void payWaitlistChargeByTransfer(Student student, CourseEnrollment waiting) {
        Long invoiceId = jdbc.queryForObject("select invoice_id from course_enrollment_application where course_enrollment_id = ?", Long.class, waiting.getId());
        CourseTransferReceiptForm form = transferReceiptOf(15000);
        Long receiptId = receiptSubmissionPort.submitReceiptCoveringCourseAdmission(signedInAs(student), invoiceId, form.file(), List.of(),
                form.declaredAmount(), form.transferDate(), form.operationNumber(), form.originAccount(), form.holderName(), form.bankName(),
                newIdempotencyKey());
        approvePaymentReceiptUseCase.approve(receiptId, persistAdministrative().getId(), PaymentVerification.none());
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(columnOf(List.of(invoiceId), "payment_status")).containsOnly("PAID"));
    }

    private void payInCash(Student student, Person admin, Long invoiceId) {
        Money amount = invoiceRepository.findById(invoiceId).orElseThrow().getAmounts().outstandingAmount().value();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(admin.getId().toString(), null, "ROLE_ADMINISTRATIVO"));
        try {
            String fingerprint = previewCashPaymentUseCase.previewCashPayment(student.getId(), amount).fingerprint();
            registerCashPaymentUseCase.registerCashPayment(student.getId(),
                    new RegisterCashPaymentRequest(amount, null, null, null, fingerprint), "cash-late-" + System.nanoTime());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void staffEnrollmentInAStartedCourseHoldsTheSeatUntilTheElapsedMonthsArePaidAndWithdrawalStopsTheRest() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        Student student = persistStudent();
        LateCourse course = persistStartedCourse(6, 1);
        Person admin = persistAdministrative();

        CourseEnrollment held = enrollByStaff(student, course);
        CourseEnrollment second = enrollByStaff(persistStudent(), course);
        List<Long> invoiceIds = heldInvoicesOf(held);

        assertThat(held.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(held.getSeatHeldUntil()).isEqualTo(LocalDateTime.now(MutableClock.INSTANCE).plusHours(72));
        assertThat(second.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(second.getSeatHeldUntil()).isNull();
        assertThat(invoiceIds).hasSize(3);

        payInCash(student, admin, invoiceIds.getFirst());
        payInCash(student, admin, invoiceIds.get(1));
        payInCash(student, admin, invoiceIds.getLast());

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(reload(held).getStatus()).isEqualTo(EnrollmentStatus.ENROLLED));
        assertThat(reload(held).getSeatHeldUntil()).isNull();

        courseEnrollmentService.withdraw(held.getId(), EnrollmentWithdrawal.forNonpaymentEffectiveOn(LATE_ENTRY_DAY));
        LocalDate nextMonth = LocalDate.of(2031, 2, 10);
        MutableClock.INSTANCE.setDate(nextMonth);

        assertThat(rowProcessor.reportCourseEnrollmentIssuance(held.getId(), YearMonth.from(nextMonth), nextMonth).issuedInvoiceIds()).isEmpty();
    }

    private Long submitTransferFor(Student student, Long invoiceId) {
        CourseTransferReceiptForm form = transferReceiptOf(15000);
        return receiptSubmissionPort.submitReceiptCoveringCourseAdmission(signedInAs(student), invoiceId, form.file(), List.of(),
                form.declaredAmount(), form.transferDate(), form.operationNumber(), form.originAccount(), form.holderName(), form.bankName(),
                newIdempotencyKey());
    }

    @Test
    void anExpiredSeatIsNotReleasedWhileAPaymentIsUnderReview() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        Student student = persistStudent();
        CourseEnrollment held = enrollByStaff(student, persistStartedCourse(6, 1));
        List<Long> invoiceIds = heldInvoicesOf(held);
        submitTransferFor(student, invoiceIds.getFirst());

        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY.plusDays(4));
        expiryJob.expireWaitlists();

        assertThat(reload(held).getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(columnOf(invoiceIds, "payment_status")).doesNotContain("CANCELLED");
    }

    @Test
    void aTransferApprovedForLessThanTheInstallmentStaysAsCreditWhenTheSeatExpires() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        Student student = persistStudent();
        CourseEnrollment held = enrollByStaff(student, persistStartedCourse(6, 1));
        List<Long> invoiceIds = heldInvoicesOf(held);
        Long receiptId = submitTransferFor(student, invoiceIds.getFirst());
        approvePaymentReceiptUseCase.approve(receiptId, persistAdministrative().getId(),
                new PaymentVerification(ars(BigDecimal.valueOf(10000)), null, "Transferencia por un monto menor"));

        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY.plusDays(4));
        expiryJob.expireWaitlists();

        assertThat(reload(held).getStatus()).isEqualTo(EnrollmentStatus.WAITLIST_EXPIRED);
        assertThat(columnOf(invoiceIds, "payment_status")).containsOnly("CANCELLED");
        assertThat(jdbc.queryForObject("select unallocated_credit_amount from student_current_account where id = (select student_current_account_id from invoice where id = ?)",
                BigDecimal.class, invoiceIds.getFirst())).isEqualByComparingTo("10000");
    }

    @Test
    void anUnpaidSeatIsReleasedAfterSeventyTwoHoursAndTheNextWaitlistedStudentGetsAHeldSeat() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        LateCourse course = persistStartedCourse(6, 1);
        CourseEnrollment held = enrollByStaff(persistStudent(), course);
        Student waitingStudent = persistStudent();
        CourseEnrollment waiting = enrollByStaff(waitingStudent, course);
        List<Long> invoiceIds = heldInvoicesOf(held);
        payWaitlistChargeByTransfer(waitingStudent, waiting);

        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY.plusDays(2));
        assertThat(seatHolds.findExpiredSeatHoldIds()).doesNotContain(held.getId());
        assertThat(reload(waiting).getSeatHeldUntil()).isNull();

        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY.plusDays(4));
        expiryJob.expireWaitlists();

        assertThat(reload(held).getStatus()).isEqualTo(EnrollmentStatus.WAITLIST_EXPIRED);
        assertThat(columnOf(invoiceIds, "payment_status")).containsOnly("CANCELLED");
        assertThat(reload(waiting).getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(reload(waiting).getSeatHeldUntil()).isNotNull();
        assertThat(heldInvoicesOf(reload(waiting))).hasSize(3);
    }

    private void assertReleasedWithCredit(CourseEnrollment held, List<Long> invoiceIds) {
        assertThat(reload(held).getStatus()).isEqualTo(EnrollmentStatus.WAITLIST_EXPIRED);
        assertThat(columnOf(invoiceIds, "payment_status")).containsExactly("PAID", "CANCELLED", "CANCELLED");
        assertThat(jdbc.queryForObject("select free_credit_amount from credit_note where invoice_id = ? and reason = 'COURSE_SEAT_RELEASED'",
                BigDecimal.class, invoiceIds.getFirst())).isEqualByComparingTo("15000");
    }

    @Test
    void anExpiredSeatWithSomeMonthsPaidKeepsThemAsCreditAndChargesThemAgainOnReentry() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        Student student = persistStudent();
        LateCourse course = persistStartedCourse(6, 1);
        Person admin = persistAdministrative();
        CourseEnrollment held = enrollByStaff(student, course);
        List<Long> invoiceIds = heldInvoicesOf(held);
        payInCash(student, admin, invoiceIds.getFirst());

        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY.plusDays(4));
        expiryJob.expireWaitlists();

        assertReleasedWithCredit(held, invoiceIds);

        CourseEnrollment again = enrollByStaff(student, course);

        assertThat(again.getSeatHeldUntil()).isNotNull();
        assertThat(heldInvoicesOf(again)).hasSize(3).doesNotContainAnyElementsOf(invoiceIds);
    }

    @Test
    void theMonthsBetweenTheAdmissionAndTheFirstMonthlyRunAreBilled() {
        MutableClock.INSTANCE.setDate(LATE_ENTRY_DAY);
        Student student = persistStudent();
        LateCourse course = persistStartedCourse(6);
        Person admin = persistAdministrative();
        CourseEnrollment held = enrollByStaff(student, course);
        heldInvoicesOf(held).forEach(invoiceId -> payInCash(student, admin, invoiceId));
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(reload(held).getStatus()).isEqualTo(EnrollmentStatus.ENROLLED));
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(jdbc.queryForObject(
                "select count(*) from invoice_line where course_enrollment_id = ?", Integer.class, held.getId())).isEqualTo(3));
        chooseMonthlyPlan(held, course, admin);

        LocalDate twoMonthsLater = LocalDate.of(2031, 3, 5);
        MutableClock.INSTANCE.setDate(twoMonthsLater);
        List<Long> issued = rowProcessor.reportCourseEnrollmentIssuance(held.getId(), YearMonth.from(twoMonthsLater), twoMonthsLater).issuedInvoiceIds();

        assertThat(issued).hasSize(2).extracting(id -> invoiceRepository.findInvoiceWithLinesById(id).orElseThrow().getPeriod())
                .containsExactly(YearMonth.of(2031, 2), YearMonth.of(2031, 3));
    }

    private void chooseMonthlyPlan(CourseEnrollment enrollment, LateCourse course, Person admin) {
        transactionTemplate.executeWithoutResult(status -> {
            PaymentPlanOption option = new PaymentPlanOption();
            option.setCourseId(course.courseId());
            option.setDescription("Mensual");
            option.setCadence(PaymentPlanCadence.MONTHLY);
            option.setCreatedByPersonId(admin.getId());
            entityManager.persist(option);
            PaymentPlanSelection selection = new PaymentPlanSelection();
            selection.setCourseEnrollment(entityManager.find(CourseEnrollment.class, enrollment.getId()));
            selection.setPaymentPlanOption(option);
            selection.setEffectiveFrom(YearMonth.from(LATE_ENTRY_DAY));
            selection.setCreatedByPersonId(admin.getId());
            entityManager.persist(selection);
        });
    }
}
