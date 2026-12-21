package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.collections.service.StudentOverdueDebtFinder;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockRuleRepository;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockGuardPortAdapter;
import com.red_escuela.backend.billing.debtblock.service.StudentDebtBlockFinder;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementPageQuery;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortDirection;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortField;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementStanding;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementItemResponse;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementPageResponse;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.AddressRepository;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.red_escuela.backend.shared.domain.TestMoney.ars;
import static com.red_escuela.backend.shared.domain.TestMoney.usd;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AccountStatementReaderIT extends AbstractIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 20);
    private static final String TAG = "Zqx";

    @Autowired
    private NamedParameterJdbcTemplate namedJdbc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private Clock clock;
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
    private DebtBlockRuleRepository ruleRepository;
    @Autowired
    private DebtBlockExceptionRepository exceptionRepository;
    @Autowired
    private StudentOverdueDebtFinder overdueDebtFinder;
    @Autowired
    private StudentCurrentAccountService accountService;
    @Autowired
    private com.red_escuela.backend.billing.invoice.repository.InvoiceRepository invoiceRepository;

    private Institution institution;
    private Term term;
    private int sequence = 0;
    private BillingMode mode = BillingMode.FULL;

    private Student upToDate;
    private Student overdueOne;
    private Student blocked;
    private Student excepted;
    private Student accented;
    private Student withdrawn;
    private Student twoCurrencies;
    private Student invoiceOnly;
    private Student noActivity;

    @BeforeEach
    void seedScenario() {
        MutableClock.INSTANCE.setDate(TODAY);
        institution = new Institution();
        institution.setName("Instituto estados " + System.nanoTime());
        institution = institutionRepository.save(institution);
        Term created = com.red_escuela.backend.testsupport.TermFixtures.newTerm();
        created.setYear(2026);
        created.setStatus(StatusType.ACTIVE);
        term = termRepository.save(created);
        setRule(DebtBlockContext.SUBJECT_ENROLLMENT, true, 1);
        setRule(DebtBlockContext.FINAL_EXAM, true, 1);

        upToDate = student("Alvarez", "Ana", null);
        enroll(upToDate, "Zqx Logistica", EnrollmentStatus.ENROLLED);
        payment(upToDate, "APPROVED", LocalDate.of(2026, 11, 10), "5000.00", "0.00", Currency.ARS);
        payment(upToDate, "REFUNDED", LocalDate.of(2026, 11, 15), "9000.00", "9000.00", Currency.ARS);
        payment(upToDate, "PENDING", null, "7000.00", "0.00", Currency.ARS);

        overdueOne = student("Benitez", "Bruno", null);
        CourseEnrollment seguridad = enroll(overdueOne, "Zqx Seguridad", EnrollmentStatus.ENROLLED);
        overdue(seguridad, LocalDate.of(2026, 10, 10), ars(62000));
        BillingTestFixtures.invoice().forCourseEnrollment(seguridad).forPeriod(YearMonth.of(2026, 12)).dueOn(LocalDate.of(2026, 12, 10))
                .withBaseAmount(ars(9999)).inState(InvoicePaymentStatus.PENDING).build();

        blocked = student("Cabral", "Carla", null);
        CourseEnrollment first = enroll(blocked, "Zqx Logistica", EnrollmentStatus.ENROLLED);
        CourseEnrollment second = enroll(blocked, "Zqx Otra", EnrollmentStatus.ENROLLED);
        overdue(second, LocalDate.of(2026, 10, 1), ars(40000));
        overdue(first, LocalDate.of(2026, 9, 1), ars(60000));
        overdue(first, LocalDate.of(2026, 8, 1), ars(86000));
        payment(blocked, "APPROVED", LocalDate.of(2026, 7, 3), "1000.00", "0.00", Currency.ARS);

        excepted = student("Duarte", "Dario", null);
        CourseEnrollment exceptedEnrollment = enroll(excepted, "Zqx Seguridad", EnrollmentStatus.IN_PROGRESS);
        overdue(exceptedEnrollment, LocalDate.of(2026, 10, 5), ars(30000));
        overdue(exceptedEnrollment, LocalDate.of(2026, 10, 6), ars(30000));
        grantException(excepted, DebtBlockContext.SUBJECT_ENROLLMENT);
        grantException(excepted, DebtBlockContext.FINAL_EXAM);

        accented = student("Núñez", "Paula", null);
        enroll(accented, "Zqx Logistica", EnrollmentStatus.ENROLLED);

        withdrawn = student("Zorrilla", "Walter", LocalDateTime.of(2026, 6, 1, 0, 0));
        overdue(enroll(withdrawn, "Zqx Seguridad", EnrollmentStatus.ENROLLED), LocalDate.of(2026, 10, 5), ars(1000));

        twoCurrencies = student("Ferrari", "Franco", null);
        CourseEnrollment multi = enroll(twoCurrencies, "Zqx Logistica", EnrollmentStatus.ENROLLED);
        overdue(multi, LocalDate.of(2026, 10, 2), ars(1000));
        overdue(multi, LocalDate.of(2026, 10, 3), usd(3000));
        overdue(multi, LocalDate.of(2026, 10, 4), usd(3000));

        invoiceOnly = student("Gimenez", "Gabriela", null);
        CourseEnrollment dropped = enroll(invoiceOnly, "Zqx Baja", EnrollmentStatus.WITHDRAWN);
        BillingTestFixtures.invoice().forCourseEnrollment(dropped).forPeriod(YearMonth.of(2026, 12)).dueOn(LocalDate.of(2026, 12, 10))
                .withBaseAmount(ars(500)).inState(InvoicePaymentStatus.PENDING).build();

        noActivity = student("Sinalta", "Sofia", null);
        enroll(noActivity, "Zqx Baja", EnrollmentStatus.WITHDRAWN);
    }

    private AccountStatementReader reader() {
        CurrentBillingModePort currentMode = () -> mode;
        return new AccountStatementReader(namedJdbc, new StudentDebtBlockFinder(currentMode, ruleRepository, exceptionRepository, overdueDebtFinder, clock));
    }

    private AccountStatementPageResponse page(AccountStatementStanding status, String search, String career, AccountStatementSortField sortBy,
                                              AccountStatementSortDirection direction, int page, int size) {
        return reader().readPage(new AccountStatementPageQuery(status, search, career, sortBy, direction, page, size));
    }

    private AccountStatementPageResponse all() {
        return page(null, TAG, null, AccountStatementSortField.STANDING, AccountStatementSortDirection.DESC, 0, 100);
    }

    private Map<Long, AccountStatementItemResponse> byStudent(AccountStatementPageResponse response) {
        return response.items().stream().collect(Collectors.toMap(AccountStatementItemResponse::studentId, Function.identity()));
    }

    private List<Long> idsOf(AccountStatementPageResponse response) {
        return response.items().stream().map(AccountStatementItemResponse::studentId).toList();
    }

    @Test
    void listsOnlyNonWithdrawnStudentsWithActiveEnrollmentOrAnyInvoice() {
        assertThat(idsOf(all())).containsExactlyInAnyOrder(upToDate.getId(), overdueOne.getId(), blocked.getId(), excepted.getId(), accented.getId(),
                twoCurrencies.getId(), invoiceOnly.getId());
    }

    @Test
    void upToDateStudentHasNoDebtAndTheLastValidPayment() {
        AccountStatementItemResponse item = byStudent(all()).get(upToDate.getId());

        assertThat(item.standing()).isEqualTo(AccountStatementStanding.UP_TO_DATE);
        assertThat(item.overdueInstallments()).isZero();
        assertThat(item.overdueDebt()).isNull();
        assertThat(item.lastPaymentDate()).isEqualTo(LocalDate.of(2026, 11, 10));
        assertThat(item.fullName()).isEqualTo("ZqxAlvarez, Ana");
        assertThat(item.file()).isEqualTo(fileOf(upToDate));
        assertThat(item.dni()).isEqualTo(upToDate.getPerson().getDni());
        assertThat(item.careerName()).isEqualTo("Zqx Logistica");
    }

    @Test
    void studentWithOverdueInstallmentIsOverdueWithItsDebtAndCareer() {
        AccountStatementItemResponse item = byStudent(all()).get(overdueOne.getId());

        assertThat(item.standing()).isEqualTo(AccountStatementStanding.OVERDUE);
        assertThat(item.overdueInstallments()).isEqualTo(1);
        assertThat(item.overdueDebt()).isEqualTo(ars(62000));
        assertThat(item.careerName()).isEqualTo("Zqx Seguridad");
        assertThat(item.lastPaymentDate()).isNull();
    }

    @Test
    void ruleThatAllowsNoOverdueDocumentBlocksTheStudentWithASingleOne() {
        setRule(DebtBlockContext.SUBJECT_ENROLLMENT, true, 0);
        setRule(DebtBlockContext.FINAL_EXAM, true, 0);

        Map<Long, AccountStatementItemResponse> items = byStudent(all());

        assertThat(items.get(overdueOne.getId()).standing()).isEqualTo(AccountStatementStanding.BLOCKED);
        assertThat(items.get(upToDate.getId()).standing()).isEqualTo(AccountStatementStanding.UP_TO_DATE);
    }

    @Test
    void blockedStudentCountsEveryOverdueInstallmentAndTakesTheCareerOfTheOldestOne() {
        AccountStatementItemResponse item = byStudent(all()).get(blocked.getId());

        assertThat(item.standing()).isEqualTo(AccountStatementStanding.BLOCKED);
        assertThat(item.overdueInstallments()).isEqualTo(3);
        assertThat(item.overdueDebt()).isEqualTo(ars(186000));
        assertThat(item.careerName()).isEqualTo("Zqx Logistica");
        assertThat(item.lastPaymentDate()).isEqualTo(LocalDate.of(2026, 7, 3));
    }

    @Test
    void blockedStudentWithAnExceptionInEveryContextIsOnlyOverdue() {
        AccountStatementItemResponse item = byStudent(all()).get(excepted.getId());

        assertThat(item.standing()).isEqualTo(AccountStatementStanding.OVERDUE);
        assertThat(item.overdueInstallments()).isEqualTo(2);
    }

    @Test
    void exceptionInASingleContextStillBlocksThroughTheOtherOne() {
        exceptionRepository.findByStudentIdOrderByGrantedAtDescIdDesc(excepted.getId()).stream()
                .filter(granted -> granted.getContext() == DebtBlockContext.FINAL_EXAM)
                .forEach(granted -> granted.revoke("Revocada", LocalDateTime.of(2026, 11, 2, 0, 0), excepted.getPerson().getId()));
        exceptionRepository.flush();

        assertThat(byStudent(all()).get(excepted.getId()).standing()).isEqualTo(AccountStatementStanding.BLOCKED);
    }

    @Test
    void expiredExceptionDoesNotProtectTheStudent() {
        jdbc.update("update debt_block_exception set expires_at = ? where student_id = ?", LocalDateTime.of(2026, 11, 19, 0, 0), excepted.getId());

        assertThat(byStudent(all()).get(excepted.getId()).standing()).isEqualTo(AccountStatementStanding.BLOCKED);
    }

    @Test
    void ruleThatDoesNotBlockLeavesEveryoneOverdue() {
        setRule(DebtBlockContext.SUBJECT_ENROLLMENT, false, 0);
        setRule(DebtBlockContext.FINAL_EXAM, false, 0);

        AccountStatementPageResponse response = all();

        assertThat(response.counts().blocked()).isZero();
        assertThat(byStudent(response).get(blocked.getId()).standing()).isEqualTo(AccountStatementStanding.OVERDUE);
    }

    @Test
    void ruleThatBlocksInASingleContextIsEnough() {
        setRule(DebtBlockContext.SUBJECT_ENROLLMENT, false, 0);

        assertThat(byStudent(all()).get(blocked.getId()).standing()).isEqualTo(AccountStatementStanding.BLOCKED);
    }

    @Test
    void missingRuleBehavesAsZeroAllowed() {
        jdbc.update("delete from debt_block_rule");

        assertThat(byStudent(all()).get(blocked.getId()).standing()).isEqualTo(AccountStatementStanding.BLOCKED);
    }

    @Test
    void ruleCountingOnlySomeInvoiceTypesIgnoresTheOthers() {
        jdbc.update("update debt_block_rule set counted_invoice_types = 'EXAM_FEE'");

        assertThat(all().counts().blocked()).isZero();
    }

    @Test
    void nobodyIsBlockedWhenBillingModeIsNotFull() {
        for (BillingMode notFull : List.of(BillingMode.OFF, BillingMode.MIRROR)) {
            mode = notFull;

            AccountStatementPageResponse response = all();

            assertThat(response.counts().blocked()).isZero();
            assertThat(byStudent(response).get(blocked.getId()).standing()).isEqualTo(AccountStatementStanding.OVERDUE);
        }
    }

    @Test
    void blockedStandingMatchesTheRealDebtBlockGuardForEveryStudent() {
        for (boolean blocks : List.of(true, false)) {
            for (int allowed : List.of(0, 1, 2, 3)) {
                setRule(DebtBlockContext.SUBJECT_ENROLLMENT, blocks, allowed);
                setRule(DebtBlockContext.FINAL_EXAM, true, allowed);
                DebtBlockGuardPortAdapter guard = new DebtBlockGuardPortAdapter(() -> mode, ruleRepository, exceptionRepository, overdueDebtFinder, clock);
                Map<Long, AccountStatementItemResponse> items = byStudent(all());

                for (Student student : List.of(upToDate, overdueOne, blocked, excepted, accented, twoCurrencies, invoiceOnly)) {
                    boolean guardBlocks = false;
                    for (DebtBlockContext context : DebtBlockContext.values()) {
                        try {
                            guard.verifyAllowed(student.getId(), context, DebtBlockOverride.GENERAL);
                        } catch (RuntimeException blockedByGuard) {
                            guardBlocks = true;
                        }
                    }
                    assertThat(items.get(student.getId()).standing() == AccountStatementStanding.BLOCKED)
                            .as("student %s blocks=%s allowed=%s", student.getPerson().getLastname(), blocks, allowed).isEqualTo(guardBlocks);
                }
            }
        }
    }

    @Test
    void studentWithSeveralCurrenciesShowsTheCurrencyOfTheBiggestDebtAndEveryInstallment() {
        AccountStatementItemResponse item = byStudent(all()).get(twoCurrencies.getId());

        assertThat(item.overdueInstallments()).isEqualTo(3);
        assertThat(item.overdueDebt()).isEqualTo(usd(6000));
    }

    @Test
    void studentWithOnlyAnInvoiceIsListedWithoutCareer() {
        AccountStatementItemResponse item = byStudent(all()).get(invoiceOnly.getId());

        assertThat(item.standing()).isEqualTo(AccountStatementStanding.UP_TO_DATE);
        assertThat(item.careerName()).isNull();
    }

    @Test
    void countsSplitOverdueIncludingBlockedAndUpToDate() {
        AccountStatementPageResponse response = all();

        assertThat(response.counts().all()).isEqualTo(7);
        assertThat(response.counts().blocked()).isEqualTo(2);
        assertThat(response.counts().overdue()).isEqualTo(4);
        assertThat(response.counts().upToDate()).isEqualTo(3);
        assertThat(response.counts().overdue() + response.counts().upToDate()).isEqualTo(response.counts().all());
    }

    @Test
    void statusOverdueIncludesBlockedStudentsAndBlockedIsASubset() {
        AccountStatementPageResponse overdueOnes = page(AccountStatementStanding.OVERDUE, TAG, null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 100);
        AccountStatementPageResponse blockedOnes = page(AccountStatementStanding.BLOCKED, TAG, null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 100);
        AccountStatementPageResponse upToDateOnes = page(AccountStatementStanding.UP_TO_DATE, TAG, null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 100);

        assertThat(idsOf(overdueOnes)).containsExactlyInAnyOrder(overdueOne.getId(), blocked.getId(), excepted.getId(), twoCurrencies.getId());
        assertThat(idsOf(blockedOnes)).containsExactlyInAnyOrder(blocked.getId(), twoCurrencies.getId());
        assertThat(idsOf(upToDateOnes)).containsExactlyInAnyOrder(upToDate.getId(), accented.getId(), invoiceOnly.getId());
        assertThat(overdueOnes.totalElements()).isEqualTo(4);
        assertThat(blockedOnes.totalElements()).isEqualTo(2);
        assertThat(blockedOnes.counts()).isEqualTo(overdueOnes.counts());
    }

    @Test
    void searchIgnoresCaseAndAccents() {
        assertThat(idsOf(page(null, "NUNEZ", null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10))).containsExactly(accented.getId());
        assertThat(idsOf(page(null, "zqxnúñez", null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10))).containsExactly(accented.getId());
        assertThat(idsOf(page(null, "paula zqxnunez", null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10))).containsExactly(accented.getId());
    }

    @Test
    void searchMatchesByFileAndByDni() {
        assertThat(idsOf(page(null, fileOf(blocked), null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10))).contains(blocked.getId());
        assertThat(idsOf(page(null, blocked.getPerson().getDni(), null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10))).contains(blocked.getId());
        assertThat(idsOf(page(null, fileOf(blocked).toLowerCase(), null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10))).contains(blocked.getId());
    }

    @Test
    void searchTreatsPercentAsALiteralCharacter() {
        assertThat(page(null, "%", null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10).items()).isEmpty();
    }

    @Test
    void searchNarrowsTheCountsButStatusDoesNot() {
        AccountStatementPageResponse response = page(AccountStatementStanding.UP_TO_DATE, "ZqxCabral", null, AccountStatementSortField.STUDENT,
                AccountStatementSortDirection.ASC, 0, 10);

        assertThat(response.items()).isEmpty();
        assertThat(response.totalElements()).isZero();
        assertThat(response.counts().all()).isEqualTo(1);
        assertThat(response.counts().blocked()).isEqualTo(1);
    }

    @Test
    void careerFilterKeepsOnlyThatCareerAndTheFacetListsEveryCareerOfTheSearch() {
        AccountStatementPageResponse response = page(null, TAG, "Zqx Seguridad", AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 10);

        assertThat(idsOf(response)).containsExactlyInAnyOrder(overdueOne.getId(), excepted.getId());
        assertThat(response.counts().all()).isEqualTo(2);
        assertThat(response.careers()).containsExactly("Zqx Logistica", "Zqx Seguridad");
    }

    @Test
    void sortByStudentOrdersByLastNameInBothDirections() {
        List<Long> expected = List.of(upToDate, overdueOne, blocked, excepted, twoCurrencies, invoiceOnly, accented).stream().map(Student::getId).toList();

        assertThat(idsOf(page(null, TAG, null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.ASC, 0, 100))).containsExactlyElementsOf(expected);
        assertThat(idsOf(page(null, TAG, null, AccountStatementSortField.STUDENT, AccountStatementSortDirection.DESC, 0, 100)))
                .containsExactlyElementsOf(expected.reversed());
    }

    @Test
    void sortByCareerOrdersByNameWithoutCareerLast() {
        List<String> careers = page(null, TAG, null, AccountStatementSortField.CAREER, AccountStatementSortDirection.ASC, 0, 100).items().stream()
                .map(AccountStatementItemResponse::careerName).toList();

        assertThat(careers).containsExactly("Zqx Logistica", "Zqx Logistica", "Zqx Logistica", "Zqx Logistica", "Zqx Seguridad", "Zqx Seguridad", null);
    }

    @Test
    void sortByOverdueInstallmentsOrdersByCountWithIdTieBreak() {
        List<Long> descending = idsOf(page(null, TAG, null, AccountStatementSortField.OVERDUE_INSTALLMENTS, AccountStatementSortDirection.DESC, 0, 100));

        assertThat(descending.subList(0, 4)).containsExactly(blocked.getId(), twoCurrencies.getId(), excepted.getId(), overdueOne.getId());
        assertThat(idsOf(page(null, TAG, null, AccountStatementSortField.OVERDUE_INSTALLMENTS, AccountStatementSortDirection.ASC, 0, 100)).subList(0, 3))
                .containsExactlyInAnyOrder(upToDate.getId(), accented.getId(), invoiceOnly.getId());
    }

    @Test
    void sortByDebtOrdersByAmountDescending() {
        List<Long> ids = idsOf(page(null, TAG, null, AccountStatementSortField.DEBT, AccountStatementSortDirection.DESC, 0, 100));

        assertThat(ids.subList(0, 4)).containsExactly(blocked.getId(), overdueOne.getId(), excepted.getId(), twoCurrencies.getId());
    }

    @Test
    void sortByLastPaymentPutsStudentsWithoutPaymentLast() {
        List<Long> ids = idsOf(page(null, TAG, null, AccountStatementSortField.LAST_PAYMENT, AccountStatementSortDirection.DESC, 0, 100));
        List<Long> ascending = idsOf(page(null, TAG, null, AccountStatementSortField.LAST_PAYMENT, AccountStatementSortDirection.ASC, 0, 100));

        assertThat(ids.subList(0, 2)).containsExactly(upToDate.getId(), blocked.getId());
        assertThat(ascending.subList(0, 2)).containsExactly(blocked.getId(), upToDate.getId());
    }

    @Test
    void defaultStandingOrderPutsBlockedFirstThenOverdueThenUpToDateByDebtThenLastName() {
        List<Long> ids = idsOf(all());

        assertThat(ids).containsExactly(blocked.getId(), twoCurrencies.getId(), overdueOne.getId(), excepted.getId(),
                upToDate.getId(), invoiceOnly.getId(), accented.getId());
    }

    @Test
    void ascendingStandingOrderPutsUpToDateFirst() {
        List<Long> ids = idsOf(page(null, TAG, null, AccountStatementSortField.STANDING, AccountStatementSortDirection.ASC, 0, 100));

        assertThat(ids.subList(0, 3)).containsExactlyInAnyOrder(upToDate.getId(), invoiceOnly.getId(), accented.getId());
    }

    @Test
    void paginationSlicesTheOrderedListAndKeepsTheTotals() {
        List<Long> full = idsOf(all());
        List<Long> collected = new ArrayList<>();
        for (int pageNumber = 0; pageNumber < 3; pageNumber++) {
            AccountStatementPageResponse response = page(null, TAG, null, AccountStatementSortField.STANDING, AccountStatementSortDirection.DESC, pageNumber, 3);
            assertThat(response.totalElements()).isEqualTo(7);
            assertThat(response.page()).isEqualTo(pageNumber);
            assertThat(response.size()).isEqualTo(3);
            assertThat(response.counts().all()).isEqualTo(7);
            collected.addAll(idsOf(response));
        }

        assertThat(collected).containsExactlyElementsOf(full);
    }

    @Test
    void pageBeyondTheEndIsEmptyButKeepsTotals() {
        AccountStatementPageResponse response = page(null, TAG, null, AccountStatementSortField.STANDING, AccountStatementSortDirection.DESC, 5, 10);

        assertThat(response.items()).isEmpty();
        assertThat(response.totalElements()).isEqualTo(7);
    }

    @Test
    void sizeIsCappedAtTheMaximumPageSize() {
        assertThat(page(null, TAG, null, AccountStatementSortField.STANDING, AccountStatementSortDirection.DESC, 0, 100000).size())
                .isEqualTo(com.red_escuela.backend.shared.pagination.PageResponse.MAX_SIZE);
    }

    @Test
    void summaryBlockedAndOverdueStudentsMatchTheListingCounts() {
        AccountStatementSummaryReader summaryReader = new AccountStatementSummaryReader(namedJdbc, invoiceRepository, reader(), clock);

        var summary = summaryReader.readSummary();
        var counts = reader().readCounts();

        assertThat(summary.blockedStudents()).isEqualTo(counts.blocked());
        assertThat(summary.studentsWithOverdue()).isEqualTo(counts.overdue());
        assertThat(summary.month()).isEqualTo("2026-11");
    }

    @Test
    void summaryCollectsOnlyValidPaymentsOfTheCurrentMonthPerCurrency() {
        AccountStatementSummaryReader summaryReader = new AccountStatementSummaryReader(namedJdbc, invoiceRepository, reader(), clock);
        var before = summaryReader.readSummary();
        payment(upToDate, "APPROVED", LocalDate.of(2026, 11, 2), "1000.00", "100.00", Currency.ARS);
        payment(upToDate, "APPROVED", LocalDate.of(2026, 10, 31), "5000.00", "0.00", Currency.ARS);
        payment(upToDate, "APPROVED", LocalDate.of(2026, 12, 1), "5000.00", "0.00", Currency.ARS);
        payment(twoCurrencies, "APPROVED", LocalDate.of(2026, 11, 3), "40.00", "0.00", Currency.USD);

        var after = summaryReader.readSummary();

        var arsBefore = before.collected().stream().filter(entry -> entry.amount().currency() == Currency.ARS).findFirst().orElseThrow();
        var arsAfter = after.collected().stream().filter(entry -> entry.amount().currency() == Currency.ARS).findFirst().orElseThrow();
        assertThat(arsAfter.payments()).isEqualTo(arsBefore.payments() + 1);
        assertThat(arsAfter.amount().amount().subtract(arsBefore.amount().amount())).isEqualByComparingTo("900.00");
        var usdAfter = after.collected().stream().filter(entry -> entry.amount().currency() == Currency.USD).findFirst().orElseThrow();
        assertThat(usdAfter.payments()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void summaryAlwaysListsArsAndSumsOverdueDebtPerCurrency() {
        AccountStatementSummaryReader summaryReader = new AccountStatementSummaryReader(namedJdbc, invoiceRepository, reader(), clock);

        var summary = summaryReader.readSummary();

        assertThat(summary.collected().get(0).amount().currency()).isEqualTo(Currency.ARS);
        assertThat(summary.overdueDebt().get(0).currency()).isEqualTo(Currency.ARS);
        assertThat(summary.overdueDebt().stream().filter(money -> money.currency() == Currency.USD).findFirst().orElseThrow().amount())
                .isGreaterThanOrEqualTo(usd(6000).amount());
    }

    @Test
    void summaryCountsOnlyInvoicesIssuedInTheCurrentMonth() {
        AccountStatementSummaryReader summaryReader = new AccountStatementSummaryReader(namedJdbc, invoiceRepository, reader(), clock);
        int before = summaryReader.readSummary().issuedInvoices();
        overdue(enrollmentOf(overdueOne), LocalDate.of(2026, 11, 5), ars(100));
        overdue(enrollmentOf(overdueOne), LocalDate.of(2026, 10, 5), ars(100));

        assertThat(summaryReader.readSummary().issuedInvoices()).isEqualTo(before + 1);
    }

    private CourseEnrollment enrollmentOf(Student student) {
        return courseEnrollmentRepository.findAll().stream().filter(candidate -> candidate.getStudent().getId().equals(student.getId())).findFirst().orElseThrow();
    }

    private String fileOf(Student student) {
        return jdbc.queryForObject("select file from person where id = ?", String.class, student.getPerson().getId());
    }

    private void setRule(DebtBlockContext context, boolean blocks, int maxOverdueDocuments) {
        jdbc.update("insert into debt_block_rule (context, blocks, max_overdue_documents, counted_invoice_types, version, updated_at) values (?, ?, ?, null, 0, now()) "
                + "on conflict (context) do update set blocks = excluded.blocks, max_overdue_documents = excluded.max_overdue_documents, counted_invoice_types = null",
                context.name(), blocks, maxOverdueDocuments);
    }

    private void grantException(Student student, DebtBlockContext context) {
        exceptionRepository.save(DebtBlockException.grant(student.getId(), context, null, LocalDateTime.of(2026, 12, 31, 0, 0), "Acuerdo de pago",
                LocalDateTime.of(2026, 11, 1, 0, 0), student.getPerson().getId(), false));
        exceptionRepository.flush();
    }

    private void overdue(CourseEnrollment enrollment, LocalDate dueDate, Money amount) {
        BillingTestFixtures.invoice().forCourseEnrollment(enrollment).forPeriod(YearMonth.from(dueDate)).dueOn(dueDate)
                .withBaseAmount(amount).inState(InvoicePaymentStatus.OVERDUE).build();
    }

    private void payment(Student student, String status, LocalDate paidOn, String amount, String refunded, Currency currency) {
        Long accountId = accountService.findOrOpenAndLockStudentCurrentAccount(student.getId(), currency).getId();
        boolean received = !"PENDING".equals(status);
        jdbc.update("insert into payment (student_current_account_id, currency, status, gateway, method_type, amount, amount_currency, approved_amount, "
                        + "approved_amount_currency, paid_on, refunded_amount, refunded_amount_currency, registered_at, started_at, method_details, registered_by_process) "
                        + "values (?, ?, ?, 'MANUAL', 'CASH', ?::numeric, ?, ?::numeric, ?, ?, ?::numeric, ?, now(), now(), cast('{\"type\":\"CASH\"}' as jsonb), 'TEST')",
                accountId, currency.name(), status, amount, currency.name(), received ? amount : null, received ? currency.name() : null,
                received ? java.sql.Date.valueOf(paidOn) : null, refunded, currency.name());
    }

    private Student student(String lastName, String name, LocalDateTime withdrawnAt) {
        sequence++;
        Person person = new Person();
        person.setUsername("account.statement." + System.nanoTime() + "." + sequence);
        person.setDni(Long.toString(60000000L + System.nanoTime() % 30000000L + sequence));
        person.setName(name);
        person.setLastname(TAG + lastName);
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(addressRepository.save(new Address()));
        person.setStatus(StatusType.ACTIVE);
        Student student = new Student();
        student.setPerson(personRepository.save(person));
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        student.setWithdrawnAt(withdrawnAt);
        return studentRepository.save(student);
    }

    private CourseEnrollment enroll(Student student, String courseName, EnrollmentStatus status) {
        Course course = courseRepository.findAll().stream().filter(candidate -> courseName.equals(candidate.getName()) && term.getId().equals(candidate.getTerm().getId()))
                .findFirst().orElseGet(() -> {
                    Course created = new Course();
                    created.setName(courseName);
                    created.setTerm(term);
                    created.setIsActive(StatusType.ACTIVE);
                    return courseRepository.save(created);
                });
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setStatus(status);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        return courseEnrollmentRepository.save(enrollment);
    }
}
