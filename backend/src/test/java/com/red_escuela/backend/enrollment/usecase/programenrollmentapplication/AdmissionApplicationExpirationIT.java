package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.support.StudentDocumentFixtures;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.billing.operation.PaymentVerification;

import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.account.domain.AccountTestData;
import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.invariant.BillingInvariantChecker;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceTestData;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.note.service.AdmissionApplicationExpiration;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.billing.usecase.paymentreceipt.ApprovePaymentReceiptUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.RejectPaymentReceiptUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.UploadPaymentReceiptUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.SlowTest;
import com.red_escuela.backend.billing.note.service.AdmissionApplicationExpiryJob;
import com.red_escuela.backend.enrollment.api.AdmissionApplicationExpiryPort;
import jakarta.persistence.EntityManager;
import com.red_escuela.backend.billing.payment.dto.RegisterCashPaymentRequest;
import com.red_escuela.backend.billing.payment.usecase.PreviewCashPaymentUseCase;
import com.red_escuela.backend.billing.payment.usecase.RegisterCashPaymentUseCase;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-229")
@Tag("D-252")
@SlowTest(reason = "Concurrent runs with real threads and multi-stage admission scenarios (approve, receipt, expiry, payment) on the shared Spring context")
class AdmissionApplicationExpirationIT extends AbstractIntegrationTest {
    private static final LocalDate ADMISSION_END = LocalDate.now().plusDays(5);

    @Autowired private RequestProgramEnrollmentApplicationUseCase requestUseCase;
    @Autowired private ApproveProgramEnrollmentApplicationUseCase approveUseCase;
    @Autowired private ProgramEnrollmentApplicationRepository applicationRepository;
    @Autowired private com.red_escuela.backend.enrollment.service.ProgramApplicationAdmissionFeeGuard admissionFeeGuard;
    @Autowired private ProgramEnrollmentRepository programEnrollmentRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private TransactionTemplate transactionTemplate;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AdmissionApplicationExpiration expiration;
    @Autowired private AdmissionApplicationExpiryJob expiryJob;
    @Autowired private AdmissionApplicationExpiryPort expiryPort;
    @Autowired private StudentCurrentAccountService accountService;
    @Autowired private UploadPaymentReceiptUseCase uploadPaymentReceiptUseCase;
    @Autowired private ApprovePaymentReceiptUseCase approvePaymentReceiptUseCase;
    @Autowired private RejectPaymentReceiptUseCase rejectPaymentReceiptUseCase;

    @Autowired private PreviewCashPaymentUseCase previewCashPaymentUseCase;
    @Autowired private RegisterCashPaymentUseCase registerCashPaymentUseCase;

    private BillingInvariantChecker invariants;

    @BeforeEach
    void startBillingInvariantBaseline() {
        invariants = BillingInvariantChecker.startingNow(jdbc);
    }

    @AfterEach
    void resetClock() {
        org.mockito.Mockito.reset(spyOf(expiryPort));
        MutableClock.INSTANCE.reset();
    }

    private static AdmissionApplicationExpiryPort spyOf(AdmissionApplicationExpiryPort port) {
        return org.springframework.test.util.AopTestUtils.getUltimateTargetObject(port);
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

    private Person persistPreceptor() {
        return transactionTemplate.execute(status -> {
            Person preceptor = persistPerson("PREC" + System.nanoTime());
            preceptor.getRoles().add(roleRepository.findByName("PRECEPTOR").orElseThrow());
            return preceptor;
        });
    }

    private ProgramEnrollmentApplication requestApplication() {
        return transactionTemplate.execute(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto " + System.nanoTime());
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(persistPerson("9" + System.nanoTime()));
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            StudentDocumentFixtures.persistAllRequiredDocuments(entityManager, student);
            Program program = new Program();
            program.setVisibleInCatalog(true);
            program.setName("Carrera " + System.nanoTime());
            program.setTotalYears(3);
            program.setTotalCreditsRequired(0);
            entityManager.persist(program);
            com.red_escuela.backend.billing.support.PriceFixtures.persistProgramCatalogPrices(program.getId());
            Person director = persistPerson("DIR" + System.nanoTime());
            Term term = TermFixtures.newTerm();
            term.setYear(2026);
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
            template.setProgram(program);
            template.setTerm(term);
            com.red_escuela.backend.billing.planning.TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
            template.setCreatedByPersonId(director.getId());
            entityManager.persist(template);
            com.red_escuela.backend.billing.planning.TestTemplateTerms.publish(entityManager, template);
            ProgramCohort cohort = new ProgramCohort();
            cohort.markOpened(java.time.LocalDateTime.of(2000, 1, 1, 0, 0));
            cohort.setTemplateId(template.getId());
        cohort.setProgramId(template.programId());
        cohort.setTermId(template.termId());
            cohort.setIntake(CohortIntake.FIRST);
            cohort.setAdmissionStart(LocalDate.now().minusDays(30));
            cohort.setAdmissionEnd(ADMISSION_END);
            cohort.setCursadaStart(LocalDate.now());
            cohort.setCreatedBy(director);
            entityManager.persist(cohort);
            com.red_escuela.backend.billing.support.PriceFixtures.persistPriceVersion(program.getId(), null, FeeType.ENROLLMENT_FEE, "Matrícula de prueba",
                    ars(BigDecimal.valueOf(50000)), LocalDate.now().minusDays(1), director.getId());
            entityManager.flush();
            return requestUseCase.request(new RequestProgramEnrollmentApplicationCommand(student, program.getId(), cohort.getId()));
        });
    }

    private Invoice approve(ProgramEnrollmentApplication application) {
        Person preceptor = persistPreceptor();
        return transactionTemplate.execute(status -> entityManager.find(Invoice.class, approveUseCase.approve(new ApproveProgramEnrollmentApplicationCommand(application.getId(), preceptor)).getAdmissionInvoiceId()));
    }

    private void payInFull(Invoice invoice) {
        BillingTestFixtures.registerApprovedBankTransferPayment(invoice.getId(), persistPreceptor().getId());
    }

    private BankTransferReceipt uploadReceipt(Invoice invoice, ProgramEnrollmentApplication application) {
        return uploadPaymentReceiptUseCase.upload(invoice.getId(), application.getStudent().getId(),
                new MockMultipartFile("comprobante", "comprobante.pdf", "application/pdf", "%PDF-1.4 contenido de prueba".getBytes()));
    }

    private ProgramEnrollmentApplicationStatus statusOf(ProgramEnrollmentApplication application) {
        return applicationRepository.findById(application.getId()).orElseThrow().getStatus();
    }

    private String paymentStatusOf(Invoice invoice) {
        return jdbc.queryForObject("select payment_status from invoice where id = ?", String.class, invoice.getId());
    }

    private boolean isEnrolled(ProgramEnrollmentApplication application) {
        return !programEnrollmentRepository.findByStudentIdAndProgramIdAndStatusIn(
                application.getStudent().getId(), application.getProgram().getId(), List.of(ProgramEnrollmentStatus.ENROLLED)).isEmpty();
    }

    private Long accountIdOf(Invoice invoice) {
        return jdbc.queryForObject("select student_current_account_id from invoice where id = ?", Long.class, invoice.getId());
    }

    @Test
    @Tag("C-27")
    void theApplicationExpiresOnlyTheDayAfterTheAdmissionClosesAndTheInvoiceIsCancelledWithAnAutomaticCreditNote() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        long requestsBefore = jdbc.queryForObject("select count(*) from authorization_request", Long.class);

        MutableClock.INSTANCE.setDate(ADMISSION_END);
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isFalse();
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.APPROVED);
        assertThat(paymentStatusOf(invoice)).isNotEqualTo("CANCELLED");

        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isTrue();

        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        assertThat(jdbc.queryForObject("select expired_at from program_enrollment_application where id = ?", java.sql.Timestamp.class, application.getId())).isNotNull();
        assertThat(paymentStatusOf(invoice)).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForMap("select issued_by_process, issued_by_person_id, authorization_request_id, reason from credit_note where invoice_id = ?", invoice.getId()))
                .containsEntry("issued_by_process", "ADMISSION_EXPIRATION").containsEntry("issued_by_person_id", null)
                .containsEntry("authorization_request_id", null).containsEntry("reason", "CANCELLATION");
        assertThat(jdbc.queryForObject("select count(*) from authorization_request", Long.class)).isEqualTo(requestsBefore);
        assertThat(jdbc.queryForMap("select balance_amount, unallocated_credit_amount from student_current_account where id = ?", accountIdOf(invoice)))
                .satisfies(row -> assertThat(new BigDecimal(row.get("balance_amount").toString())).isEqualByComparingTo("0.00"))
                .satisfies(row -> assertThat(new BigDecimal(row.get("unallocated_credit_amount").toString())).isEqualByComparingTo("0.00"));
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-28")
    void aSecondRunLeavesASingleCreditNoteAndASingleStateChange() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        expiration.expireWhenAdmissionClosedAndUnpaid(application.getId());
        Object expiredAt = jdbc.queryForObject("select expired_at from program_enrollment_application where id = ?", Object.class, application.getId());

        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isFalse();

        assertThat(jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, invoice.getId())).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select expired_at from program_enrollment_application where id = ?", Object.class, application.getId())).isEqualTo(expiredAt);
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-28")
    void aCutAfterTheCreditNoteRollsBackThatApplicationOnlyAndTheNextRunConvergesWithoutDuplicates() {
        ProgramEnrollmentApplication cutApplication = requestApplication();
        Invoice cutInvoice = approve(cutApplication);
        ProgramEnrollmentApplication otherApplication = requestApplication();
        Invoice otherInvoice = approve(otherApplication);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        long cutEntriesBefore = jdbc.queryForObject("select count(*) from current_account_entry where student_current_account_id = ?", Long.class, accountIdOf(cutInvoice));
        org.mockito.Mockito.doAnswer(invocation -> {
            if (cutApplication.getId().equals(invocation.getArgument(0))) {
                invocation.callRealMethod();
                throw new IllegalStateException("cut after the credit note");
            }
            return invocation.callRealMethod();
        }).when(spyOf(expiryPort)).expireIfApproved(org.mockito.ArgumentMatchers.anyLong());

        expiryJob.expireApplicationsWhoseAdmissionClosedUnpaid();

        assertThat(statusOf(cutApplication)).isEqualTo(ProgramEnrollmentApplicationStatus.APPROVED);
        assertThat(paymentStatusOf(cutInvoice)).isNotEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, cutInvoice.getId())).isZero();
        assertThat(jdbc.queryForObject("select count(*) from current_account_entry where student_current_account_id = ?", Long.class, accountIdOf(cutInvoice))).isEqualTo(cutEntriesBefore);
        assertThat(statusOf(otherApplication)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        assertThat(jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, otherInvoice.getId())).isEqualTo(1L);

        org.mockito.Mockito.reset(spyOf(expiryPort));
        expiryJob.expireApplicationsWhoseAdmissionClosedUnpaid();
        expiryJob.expireApplicationsWhoseAdmissionClosedUnpaid();

        assertThat(statusOf(cutApplication)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        assertThat(paymentStatusOf(cutInvoice)).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, cutInvoice.getId())).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, otherInvoice.getId())).isEqualTo(1L);
        assertThat(statusOf(otherApplication)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-28")
    void twoConcurrentRunsExpireTheApplicationExactlyOnce() throws Exception {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Future<Boolean>> runs = List.of(
                executor.submit(() -> {
                    start.await();
                    return expiration.expireWhenAdmissionClosedAndUnpaid(application.getId());
                }),
                executor.submit(() -> {
                    start.await();
                    return expiration.expireWhenAdmissionClosedAndUnpaid(application.getId());
                }));
        start.countDown();
        long expired = 0;
        for (Future<Boolean> run : runs) {
            if (run.get(60, TimeUnit.SECONDS)) {
                expired++;
            }
        }
        executor.shutdownNow();

        assertThat(expired).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, invoice.getId())).isEqualTo(1L);
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        invariants.assertAllBillingInvariantsHold();
    }

    private void registerCashDated(ProgramEnrollmentApplication application, Money amount, LocalDate paidOn) {
        Person admin = transactionTemplate.execute(status -> {
            Person person = persistPerson("ADM" + System.nanoTime());
            person.getRoles().add(roleRepository.findByName("ADMINISTRATIVO").orElseThrow());
            return person;
        });
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(admin.getId().toString(), null, "ROLE_ADMINISTRATIVO"));
        try {
            String fingerprint = previewCashPaymentUseCase.previewCashPayment(application.getStudent().getId(), amount).fingerprint();
            registerCashPaymentUseCase.registerCashPayment(application.getStudent().getId(),
                    new RegisterCashPaymentRequest(amount, paidOn, null, null, fingerprint), "late-admission-" + System.nanoTime());
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private List<String> admissionInvoiceStatusesOf(Invoice cancelled) {
        return jdbc.queryForList("select payment_status from invoice where student_current_account_id = ? order by id", String.class, accountIdOf(cancelled));
    }

    @Test
    @Tag("D-315")
    @Tag("D-232")
    void aCashPaymentDatedWithinTheAdmissionLoadedAfterTheExpiryReissuesTheInvoiceAndEnrolls() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isTrue();
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(3));
        com.red_escuela.backend.billing.support.PriceFixtures.persistPriceVersion(application.getProgram().getId(), null, FeeType.ENROLLMENT_FEE,
                "Matrícula con aumento", ars(BigDecimal.valueOf(60000)), ADMISSION_END.plusDays(2),
                transactionTemplate.execute(status -> persistPerson("DIRP" + System.nanoTime()).getId()));

        registerCashDated(application, invoice.getAmounts().total().value(), ADMISSION_END);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(isEnrolled(application)).isTrue());
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.APPROVED);
        assertThat(admissionInvoiceStatusesOf(invoice)).containsExactly("CANCELLED", "PAID");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("D-315")
    @Tag("D-252")
    void aCashPaymentDatedAfterTheAdmissionClosedStaysAsCreditAndDoesNotEnroll() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isTrue();
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(3));

        registerCashDated(application, invoice.getAmounts().total().value(), ADMISSION_END.plusDays(1));

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(admissionInvoiceStatusesOf(invoice)).containsExactly("CANCELLED"));
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        assertThat(isEnrolled(application)).isFalse();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-26")
    void anOverdueAdmissionInvoicePaidWhileTheAdmissionIsOpenEnrollsAndNeverExpires() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END);
        jdbc.update("update invoice set due_date = ?, payment_status = 'OVERDUE' where id = ?", ADMISSION_END.minusDays(4), invoice.getId());

        payInFull(invoice);

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(isEnrolled(application)).isTrue());
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isFalse();
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.APPROVED);
        assertThat(paymentStatusOf(invoice)).isEqualTo("PAID");
    }

    @Test
    @Tag("C-29")
    void aReceiptUnderReviewTheDayOfTheClosingIsLeftOutAndEnrollsWhenApprovedAfterTheProcessRan() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END);
        BankTransferReceipt receipt = uploadReceipt(invoice, application);

        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isFalse();
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.APPROVED);
        assertThat(paymentStatusOf(invoice)).isNotEqualTo("CANCELLED");

        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(3));
        approvePaymentReceiptUseCase.approve(receipt.getId(), persistPreceptor().getId(), PaymentVerification.none());

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertThat(isEnrolled(application)).isTrue());
        assertThat(jdbc.queryForObject("select count(*) from credit_note where invoice_id = ?", Long.class, invoice.getId())).isZero();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-29")
    void anInvoiceUnderReviewIsLeftOutOfTheExpiryUntilTheReviewIsReleased() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END);
        transactionTemplate.executeWithoutResult(status -> invoiceRepository.findById(invoice.getId()).orElseThrow()
                .markPaymentUnderReview(ADMISSION_END, InvoiceTestData.ACTOR, "Comprobante subido"));
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));

        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isFalse();
        assertThat(paymentStatusOf(invoice)).isEqualTo("PAYMENT_UNDER_REVIEW");
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.APPROVED);

        transactionTemplate.executeWithoutResult(status -> invoiceRepository.findById(invoice.getId()).orElseThrow()
                .releasePaymentReviewWithoutLateTerms(ADMISSION_END.plusDays(1), InvoiceTestData.ACTOR, "Comprobante rechazado"));

        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isTrue();
        assertThat(paymentStatusOf(invoice)).isEqualTo("CANCELLED");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-29")
    void aRejectedReceiptOfAClosedAdmissionExpiresTheApplicationOnTheNextRun() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END);
        BankTransferReceipt receipt = uploadReceipt(invoice, application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isFalse();

        rejectPaymentReceiptUseCase.reject(receipt.getId(), "Comprobante ilegible", persistPreceptor().getId());
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isTrue();

        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        assertThat(paymentStatusOf(invoice)).isEqualTo("CANCELLED");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-29")
    void aPaymentAfterTheExpiryStaysAsCreditInFavorAndTheApplicationStaysExpired() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        expiration.expireWhenAdmissionClosedAndUnpaid(application.getId());
        Long accountId = accountIdOf(invoice);

        transactionTemplate.executeWithoutResult(status -> accountService.recordPaymentReceivedCredit(accountService.lockStudentCurrentAccount(accountId),
                BillingTestFixtures.seedApprovedPaymentRow(accountId, AccountTestData.ars("50000.00")), AccountTestData.ars("50000.00"), ADMISSION_END.plusDays(1), "Pago tardío"));

        assertThat(new BigDecimal(jdbc.queryForObject("select unallocated_credit_amount from student_current_account where id = ?", String.class, accountId)))
                .isEqualByComparingTo("50000.00");
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
        assertThat(isEnrolled(application)).isFalse();
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("C-29")
    void aReceiptUploadedAfterTheExpiryIsRefusedBecauseTheInvoiceIsCancelled() {
        ProgramEnrollmentApplication application = requestApplication();
        Invoice invoice = approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        expiration.expireWhenAdmissionClosedAndUnpaid(application.getId());

        assertThatThrownBy(() -> uploadReceipt(invoice, application)).isInstanceOf(RuntimeException.class);

        assertThat(paymentStatusOf(invoice)).isEqualTo("CANCELLED");
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.EXPIRED);
    }

    @Test
    @Tag("C-27")
    void theCandidateQuerySelectsApprovedApplicationsOnlyAfterTheClosingDay() {
        ProgramEnrollmentApplication application = requestApplication();
        approve(application);

        assertThat(applicationRepository.findIdsOfApprovedWithAdmissionClosedBefore(ADMISSION_END)).doesNotContain(application.getId());
        assertThat(applicationRepository.findIdsOfApprovedWithAdmissionClosedBefore(ADMISSION_END.plusDays(1))).contains(application.getId());
    }

    @Test
    void anExpiredApplicationDoesNotBlockAnotherRequestForTheSameProgram() {
        ProgramEnrollmentApplication application = requestApplication();
        approve(application);
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        expiration.expireWhenAdmissionClosedAndUnpaid(application.getId());

        assertThat(applicationRepository.findByStudentIdAndProgramIdAndStatus(application.getStudent().getId(), application.getProgram().getId(),
                ProgramEnrollmentApplicationStatus.PENDING)).isEmpty();
        assertThat(admissionFeeGuard.hasApprovedWithUnpaidAdmissionInvoice(application.getStudent().getId(), application.getProgram().getId())).isFalse();
    }

    @Test
    @Tag("D-252")
    void replayingAnApprovalWithTheSameKeyAfterTheApplicationExpiredIsRejectedAsAnInvalidState() {
        ProgramEnrollmentApplication application = requestApplication();
        Person preceptor = persistPreceptor();
        transactionTemplate.execute(status -> approveUseCase.approve(
                new ApproveProgramEnrollmentApplicationCommand(application.getId(), preceptor).withIdempotencyKey("key-1")).getAdmissionInvoiceId());
        MutableClock.INSTANCE.setDate(ADMISSION_END.plusDays(1));
        assertThat(expiration.expireWhenAdmissionClosedAndUnpaid(application.getId())).isTrue();

        assertThatThrownBy(() -> transactionTemplate.execute(status -> approveUseCase.approve(
                new ApproveProgramEnrollmentApplicationCommand(application.getId(), preceptor).withIdempotencyKey("key-1"))))
                .isInstanceOf(com.red_escuela.backend.enrollment.exception.InvalidProgramEnrollmentApplicationStateException.class);
    }

    @Test
    @Tag("D-252")
    void simultaneousApprovalsWithTheSameAndADifferentKeyIssueASingleAdmissionInvoice() throws Exception {
        ProgramEnrollmentApplication application = requestApplication();
        Person preceptor = persistPreceptor();
        java.util.concurrent.Callable<Long> sameKey = () -> transactionTemplate.execute(status -> approveUseCase.approve(
                new ApproveProgramEnrollmentApplicationCommand(application.getId(), preceptor).withIdempotencyKey("key-same")).getAdmissionInvoiceId());
        java.util.concurrent.Callable<Long> otherKey = () -> transactionTemplate.execute(status -> approveUseCase.approve(
                new ApproveProgramEnrollmentApplicationCommand(application.getId(), preceptor).withIdempotencyKey("key-other")).getAdmissionInvoiceId());

        List<com.red_escuela.backend.config.ConcurrentRace.Outcome<Long>> outcomes =
                com.red_escuela.backend.config.ConcurrentRace.run(List.of(sameKey, sameKey, otherKey));

        List<Long> invoiceIds = outcomes.stream().filter(com.red_escuela.backend.config.ConcurrentRace.Outcome::succeeded)
                .map(com.red_escuela.backend.config.ConcurrentRace.Outcome::value).distinct().toList();
        assertThat(invoiceIds).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded())
                .allSatisfy(outcome -> assertThat(outcome.failure()).isInstanceOf(com.red_escuela.backend.enrollment.exception.InvalidProgramEnrollmentApplicationStateException.class));
        assertThat(outcomes).filteredOn(com.red_escuela.backend.config.ConcurrentRace.Outcome::succeeded).isNotEmpty();
        Long accountId = jdbc.queryForObject("select student_current_account_id from invoice where id = ?", Long.class, invoiceIds.get(0));
        assertThat(jdbc.queryForObject("select count(*) from invoice where student_current_account_id = ?", Long.class, accountId)).isEqualTo(1L);
        assertThat(statusOf(application)).isEqualTo(ProgramEnrollmentApplicationStatus.APPROVED);
        invariants.assertAllBillingInvariantsHold();
    }
}
