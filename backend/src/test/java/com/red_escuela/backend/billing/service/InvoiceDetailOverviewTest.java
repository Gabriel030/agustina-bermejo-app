package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.billing.operation.PaymentVerification;

import com.red_escuela.backend.billing.operation.ReportedGatewayAllocation;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import com.red_escuela.backend.billing.dto.AdminEnrollmentBillingStatusResponse;
import com.red_escuela.backend.billing.dto.AdminInvoicePaymentResponse;
import com.red_escuela.backend.billing.dto.AdminInvoiceResponse;
import com.red_escuela.backend.billing.dto.MeEnrollmentBillingStatusResponse;
import com.red_escuela.backend.billing.dto.MeInvoicePaymentResponse;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.entity.BankTransferReceiptStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.repository.BankTransferReceiptRepository;
import com.red_escuela.backend.billing.infrastructure.MercadoPagoApprovedPayment;
import com.red_escuela.backend.billing.infrastructure.MpWebhookSignatureVerifier;
import com.red_escuela.backend.billing.usecase.paymentgateway.ProcessMpWebhookService;
import com.red_escuela.backend.billing.usecase.invoice.GetOwnCourseEnrollmentBillingStatusUseCase;
import com.red_escuela.backend.billing.usecase.invoice.GetStudentBillingOverviewUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.ApprovePaymentReceiptUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.RejectPaymentReceiptUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.UploadPaymentReceiptUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.billing.exception.NotOwnEnrollmentException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.repository.AddressRepository;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.persistence.QueryCountAssertions;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
class InvoiceDetailOverviewTest extends AbstractIntegrationTest {
    @Autowired
    private GetStudentBillingOverviewUseCase getStudentBillingOverviewUseCase;

    @Autowired
    private GetOwnCourseEnrollmentBillingStatusUseCase getOwnCourseEnrollmentBillingStatusUseCase;

    @Autowired
    private UploadPaymentReceiptUseCase uploadPaymentReceiptUseCase;

    @Autowired
    private ApprovePaymentReceiptUseCase approvePaymentReceiptUseCase;

    @Autowired
    private RejectPaymentReceiptUseCase rejectPaymentReceiptUseCase;

    @Autowired
    private BankTransferReceiptRepository bankTransferReceiptRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private com.red_escuela.backend.billing.operation.ApprovedPaymentRegistrationPort registrationPort;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private CourseEnrollmentRepository courseEnrollmentRepository;

    @Autowired
    private TermRepository termRepository;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private ObjectMapper objectMapper;

    private Person persistPerson(String username, String name, String lastname) {
        Address address = addressRepository.save(new Address());
        Person person = new Person();
        person.setUsername(username);
        person.setDni(Long.toString(Math.abs((long) (username).hashCode())));
        person.setEmail(username + "@example.com");
        person.setName(name);
        person.setLastname(lastname);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        return personRepository.save(person);
    }

    private Student persistStudent() {
        Institution institution = new Institution();
        institution.setName("Instituto de prueba " + System.nanoTime());
        institution = institutionRepository.save(institution);
        Student student = new Student();
        student.setPerson(persistPerson("alumno.detail." + System.nanoTime(), "Lucia", "Perez"));
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        return studentRepository.save(student);
    }

    private CourseEnrollment persistCourseEnrollment(Student student) {
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setStatus(StatusType.ACTIVE);
        term = termRepository.save(term);
        Course course = new Course();
        course.setName("Curso de prueba " + System.nanoTime());
        course.setTerm(term);
        course.setIsActive(StatusType.ACTIVE);
        course = courseRepository.save(course);
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        return courseEnrollmentRepository.save(enrollment);
    }

    private Invoice persistInvoice(CourseEnrollment enrollment, Money amount, int monthOffset) {
        Invoice invoice = BillingTestFixtures.invoice().forCourseEnrollment(enrollment).ofType(FeeType.MONTHLY_INSTALLMENT).forPeriod(YearMonth.of(2030, 1).plusMonths(monthOffset)).dueOn(LocalDate.of(2030, 1, 10).plusMonths(monthOffset)).withBaseAmount(amount).build();
        return invoice;
    }

    private MockMultipartFile receiptFile() {
        return new MockMultipartFile("comprobante", "comprobante.pdf", "application/pdf", "%PDF-1.4 contenido".getBytes());
    }

    private AdminInvoiceResponse adminInvoice(Student student, Long invoiceId) {
        return getStudentBillingOverviewUseCase.get(student.getId()).stream()
                .flatMap(enrollment -> enrollment.invoices().stream())
                .filter(invoice -> invoice.id().equals(invoiceId))
                .findFirst().orElseThrow();
    }

    @Test
    @Tag("D-136")
    void theOverviewListsTheFullPaymentOfAnInvoiceWithItsRecorder() {
        Person recorder = persistPerson("admin.detail1." + System.nanoTime(), "Ana", "Ruiz");
        Student student = persistStudent();
        Invoice invoice = persistInvoice(persistCourseEnrollment(student), ars(10000), 0);
        BillingTestFixtures.registerApprovedBankTransferPayment(invoice.getId(), recorder.getId());

        AdminInvoiceResponse response = adminInvoice(student, invoice.getId());

        assertThat(response.paymentStatus()).isEqualTo("PAID");
        assertThat(response.documentStatus()).isEqualTo("ISSUED");
        assertThat(response.outstandingAmount()).isEqualTo(ars(0));
        assertThat(response.paidAmount()).isEqualTo(ars(10000));
        assertThat(response.payments()).hasSize(1);
        AdminInvoicePaymentResponse payment = response.payments().get(0);
        assertThat(payment.method()).isEqualTo("TRANSFER");
        assertThat(payment.amountApplied()).isEqualTo(ars(10000));
        assertThat(payment.paymentTotal()).isEqualTo(ars(10000));
        assertThat(payment.registeredByName()).isEqualTo("Ana Ruiz");
        assertThat(payment.status()).isEqualTo("CONFIRMED");
        assertThat(response.paymentDate()).isEqualTo(payment.paidAt());
        assertThat(response.receipts()).isEmpty();
    }

    @Test
    @Tag("D-081")
    void approvingAReceiptLinksItToThePaymentItGeneratedAndTheOverviewExposesTheLink() {
        Person reviewer = persistPerson("admin.detail3." + System.nanoTime(), "Laura", "Gomez");
        Student student = persistStudent();
        Invoice invoice = persistInvoice(persistCourseEnrollment(student), ars(10000), 0);
        BankTransferReceipt receipt = uploadPaymentReceiptUseCase.upload(invoice.getId(), student.getId(), receiptFile());

        BankTransferReceipt approved = approvePaymentReceiptUseCase.approve(receipt.getId(), reviewer.getId(), PaymentVerification.none());

        BankTransferReceipt reloaded = bankTransferReceiptRepository.findByInvoiceIdsWithPeople(List.of(invoice.getId())).get(0);
        assertThat(reloaded.getPaymentId()).isNotNull();
        AdminInvoiceResponse response = adminInvoice(student, invoice.getId());
        assertThat(response.payments()).hasSize(1);
        assertThat(response.payments().get(0).paymentId()).isEqualTo(reloaded.getPaymentId());
        assertThat(response.payments().get(0).receiptId()).isEqualTo(approved.getId());
        assertThat(response.payments().get(0).method()).isEqualTo("TRANSFER");
        assertThat(response.payments().get(0).registeredByName()).isEqualTo("Laura Gomez");
        assertThat(response.receipts()).hasSize(1);
        assertThat(response.receipts().get(0).status()).isEqualTo("APPROVED");
        assertThat(response.receipts().get(0).reviewedByName()).isEqualTo("Laura Gomez");
        assertThat(response.receipts().get(0).uploadedByName()).isEqualTo("Lucia Perez");
    }

    @Test
    @Tag("D-081")
    void receiptsInEveryStateAreListedAndARejectedOneKeepsItsReasonWithoutLinkingAPayment() {
        Person reviewer = persistPerson("admin.detail4." + System.nanoTime(), "Laura", "Gomez");
        Student student = persistStudent();
        Invoice invoice = persistInvoice(persistCourseEnrollment(student), ars(10000), 0);
        BankTransferReceipt rejected = uploadPaymentReceiptUseCase.upload(invoice.getId(), student.getId(), receiptFile());
        rejectPaymentReceiptUseCase.reject(rejected.getId(), "Ilegible", reviewer.getId());
        uploadPaymentReceiptUseCase.upload(invoice.getId(), student.getId(), receiptFile());

        AdminInvoiceResponse response = adminInvoice(student, invoice.getId());

        assertThat(response.payments()).isEmpty();
        assertThat(response.receipts()).extracting(r -> r.status())
                .containsExactlyInAnyOrder(BankTransferReceiptStatus.REJECTED.name(), BankTransferReceiptStatus.PENDING_REVIEW.name());
        assertThat(response.receipts()).filteredOn(r -> r.status().equals("REJECTED"))
                .singleElement().satisfies(r -> assertThat(r.rejectionReason()).isEqualTo("Ilegible"));
    }

    @Test
    void theJsonNeverExposesTheStoredFilePathOrTheInternalPaymentFieldsToTheStudent() throws Exception {
        Person recorder = persistPerson("admin.detail5." + System.nanoTime(), "Ana", "Ruiz");
        Student student = persistStudent();
        CourseEnrollment enrollment = persistCourseEnrollment(student);
        Invoice invoice = persistInvoice(enrollment, ars(10000), 0);
        BankTransferReceipt receipt = uploadPaymentReceiptUseCase.upload(invoice.getId(), student.getId(), receiptFile());
        approvePaymentReceiptUseCase.approve(receipt.getId(), recorder.getId(), PaymentVerification.none());

        JsonNode admin = objectMapper.valueToTree(adminInvoice(student, invoice.getId()));
        MeEnrollmentBillingStatusResponse own = getOwnCourseEnrollmentBillingStatusUseCase.get(student.getId(), enrollment.getId());
        JsonNode me = objectMapper.valueToTree(own.invoices().get(0));

        assertThat(admin.get("receipts").get(0).has("filePath")).isFalse();
        assertThat(admin.get("receipts").get(0).has("fileName")).isTrue();
        assertThat(admin.get("payments").get(0).has("registeredByName")).isTrue();
        assertThat(me.get("payments").get(0).has("registeredByName")).isFalse();
        assertThat(me.get("payments").get(0).has("notes")).isFalse();
        assertThat(me.get("receipts").get(0).has("filePath")).isFalse();
        assertThat(me.get("receipts").get(0).has("reviewedByName")).isFalse();
        assertThat(me.get("receipts").get(0).has("uploadedByName")).isFalse();
        MeInvoicePaymentResponse payment = own.invoices().get(0).payments().get(0);
        assertThat(payment.method()).isEqualTo("TRANSFER");
        assertThat(payment.receiptId()).isEqualTo(receipt.getId());
    }

    @Test
    void aStudentCannotReadTheInstallmentsOfSomeoneElsesEnrollment() {
        Student owner = persistStudent();
        Student intruder = persistStudent();
        CourseEnrollment enrollment = persistCourseEnrollment(owner);

        assertThatThrownBy(() -> getOwnCourseEnrollmentBillingStatusUseCase.get(intruder.getId(), enrollment.getId()))
                .isInstanceOf(NotOwnEnrollmentException.class);
    }

    @Test
    void theOverviewQueryCountDoesNotGrowWithTheNumberOfInstallments() {
        Person recorder = persistPerson("admin.detail6." + System.nanoTime(), "Ana", "Ruiz");
        Student student = persistStudent();
        CourseEnrollment enrollment = persistCourseEnrollment(student);
        for (int i = 0; i < 24; i++) {
            Invoice invoice = persistInvoice(enrollment, ars(10000), i);
            if (i % 2 == 0) {
                BillingTestFixtures.payInvoiceInFull(invoice);
            } else {
                BankTransferReceipt receipt = uploadPaymentReceiptUseCase.upload(invoice.getId(), student.getId(), receiptFile());
                approvePaymentReceiptUseCase.approve(receipt.getId(), recorder.getId(), PaymentVerification.none());
            }
        }

        await().atMost(Duration.ofSeconds(60)).untilAsserted(() -> assertThat(
                jdbc.queryForObject("select count(*) from event_publication where completion_date is null", Long.class)).isZero());

        List<AdminEnrollmentBillingStatusResponse> overview = QueryCountAssertions.assertAtMostQueries(
                entityManagerFactory, 14, () -> getStudentBillingOverviewUseCase.get(student.getId()));

        assertThat(overview).hasSize(1);
        assertThat(overview.get(0).invoices()).hasSize(24);
        assertThat(overview.get(0).invoices().get(0).payments()).hasSize(1);
        assertThat(overview.get(0).invoices().get(1).receipts()).hasSize(1);
        assertThat(overview.get(0).invoices().get(1).payments()).hasSize(1);
        assertThat(overview.get(0).productName()).isEqualTo(enrollment.getCourse().getName());
        assertThat(overview.get(0).productId()).isEqualTo(enrollment.getCourse().getId());
        assertThat(overview.get(0).enrollmentId()).isEqualTo(enrollment.getId());
        assertThat(overview.get(0).invoices().get(0).studentId()).isEqualTo(student.getId());
        assertThat(overview.get(0).invoices().get(0).studentDni()).isEqualTo(student.getPerson().getDni());
    }

    private Long mercadoPagoPays(Long invoiceId, long amount) {
        String mpPaymentId = "mp-" + System.nanoTime();
        UUID publicReference = BillingTestFixtures.persistMercadoPagoCheckout(invoiceId, ars(amount));
        ProcessMpWebhookService service = new ProcessMpWebhookService(new com.red_escuela.backend.billing.payment.service.MercadoPagoWebhookRegistration(registrationPort,
                id -> Optional.of(new MercadoPagoApprovedPayment(new ReportedGatewayAllocation(publicReference, ars(amount)), 1)),
                new MpWebhookSignatureVerifier("", true)));
        service.process("", "request-" + System.nanoTime(), mpPaymentId);
        return jdbc.queryForObject("select id from payment where gateway_payment_id = ?", Long.class, mpPaymentId);
    }

    private Money sumOfAppliedAmounts(AdminInvoiceResponse response) {
        return response.payments().stream().map(AdminInvoicePaymentResponse::amountApplied).reduce(ars(0), Money::plus);
    }

    @Test
    @Tag("D-376")
    void anInvoiceFundedByAGatewayPaymentAndThenABankTransferShowsEachPaymentOnceAddingUpToWhatWasAllocated() {
        Person recorder = persistPerson("admin.detail7." + System.nanoTime(), "Ana", "Ruiz");
        Student student = persistStudent();
        Invoice invoice = persistInvoice(persistCourseEnrollment(student), ars(10000), 0);
        Long gatewayPaymentId = mercadoPagoPays(invoice.getId(), 4000);
        Long transferPaymentId = BillingTestFixtures.registerApprovedBankTransferPayment(invoice.getId(), recorder.getId());

        AdminInvoiceResponse response = adminInvoice(student, invoice.getId());

        assertThat(response.paymentStatus()).isEqualTo("PAID");
        assertThat(response.payments()).extracting(AdminInvoicePaymentResponse::method, AdminInvoicePaymentResponse::amountApplied, AdminInvoicePaymentResponse::paymentId)
                .containsExactlyInAnyOrder(tuple("TRANSFER", ars(6000), transferPaymentId), tuple("MERCADO_PAGO", ars(4000), gatewayPaymentId));
        assertThat(sumOfAppliedAmounts(response)).isEqualTo(response.paidAmount());
    }

    @Test
    @Tag("D-376")
    void anInvoiceFundedByTheLeftoverCreditOfAnEarlierPaymentAndANewPaymentShowsBothAddingUpToWhatWasAllocated() {
        Student student = persistStudent();
        CourseEnrollment enrollment = persistCourseEnrollment(student);
        Invoice first = persistInvoice(enrollment, ars(10000), 0);
        Long leftoverPaymentId = mercadoPagoPays(first.getId(), 14000);
        Invoice second = persistInvoice(enrollment, ars(10000), 1);
        Long newPaymentId = mercadoPagoPays(second.getId(), 6000);

        AdminInvoiceResponse response = adminInvoice(student, second.getId());

        assertThat(response.paymentStatus()).isEqualTo("PAID");
        assertThat(response.payments()).extracting(AdminInvoicePaymentResponse::method, AdminInvoicePaymentResponse::amountApplied, AdminInvoicePaymentResponse::paymentId)
                .containsExactlyInAnyOrder(tuple("MERCADO_PAGO", ars(6000), newPaymentId), tuple("MERCADO_PAGO", ars(4000), leftoverPaymentId));
        assertThat(sumOfAppliedAmounts(response)).isEqualTo(response.paidAmount());
    }

    @Test
    @Tag("D-376")
    void aPaidInvoiceWhoseAllocationHasNoSourcesShowsNoPaymentsAndDoesNotFail() {
        Student student = persistStudent();
        Invoice invoice = persistInvoice(persistCourseEnrollment(student), ars(10000), 0);
        BillingTestFixtures.payInvoiceInFull(invoice);
        jdbc.execute("alter table payment_allocation_source disable trigger user");
        try {
            jdbc.update("delete from payment_allocation_source where payment_allocation_id in (select id from payment_allocation where invoice_id = ?)", invoice.getId());
        } finally {
            jdbc.execute("alter table payment_allocation_source enable trigger user");
        }

        AdminInvoiceResponse response = adminInvoice(student, invoice.getId());

        assertThat(response.paymentStatus()).isEqualTo("PAID");
        assertThat(response.payments()).isEmpty();
        assertThat(response.paymentDate()).isNull();
    }
}
