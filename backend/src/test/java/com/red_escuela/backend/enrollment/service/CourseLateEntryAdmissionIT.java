package com.red_escuela.backend.enrollment.service;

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
            course.setCapacity(20);
            course.setDurationMonths(durationMonths);
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            Person director = persistPerson("DIR" + System.nanoTime());
            PriceFixtures.persistPriceVersion(null, course.getId(), FeeType.MONTHLY_INSTALLMENT, "Cuota", ars(BigDecimal.valueOf(15000)),
                    START.minusMonths(2), director.getId());
            AcademicOfferingCycle edition = CourseEditionFixtures.newEdition(course, term, AcademicOfferingCycleStatus.APPROVED, director);
            edition.setCoursePeriod(new CourseEditionPeriod(START, null, null, null));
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
}
