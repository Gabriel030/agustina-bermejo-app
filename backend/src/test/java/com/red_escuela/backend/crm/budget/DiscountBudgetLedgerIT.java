package com.red_escuela.backend.crm.budget;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetPeriod;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetUsageLevel;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetCurrencyMismatchException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetEntryAmountInvalidException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetEntryExceedsHeldException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetExceptionNotNeededException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetExceptionReasonRequiredException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetCeilingReachedException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetNotFoundException;
import com.red_escuela.backend.crm.budget.entity.DiscountBudget;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetRepository;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetTotalsQuery;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetLedger;
import com.red_escuela.backend.crm.budget.specialist.RecordDiscountBudgetEntryCommand;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.exception.ErrorCodeResponse;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class DiscountBudgetLedgerIT extends AbstractIntegrationTest {

    private static final AtomicInteger NEXT_YEAR = new AtomicInteger();

    @Autowired private DiscountBudgetLedger ledger;
    @Autowired private DiscountBudgetTotalsQuery totalsQuery;
    @Autowired private DiscountBudgetRepository budgetRepository;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JdbcTemplate jdbc;

    private Long actorId;
    private Long budgetId;

    @BeforeEach
    void createBudget() {
        transactions.executeWithoutResult(status -> {
            Address address = new Address();
            entityManager.persist(address);
            String suffix = UUID.randomUUID().toString().substring(0, 8);
            Person person = new Person();
            person.setUsername("director" + suffix);
            person.setDni(Long.toString(Math.abs((long) suffix.hashCode())));
            person.setName("Diana");
            person.setLastname("Ledger");
            person.setEmail("director" + suffix + "@example.com");
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            Role role = roleRepository.findByName("DIRECTOR").orElseThrow();
            person.getRoles().add(role);
            entityManager.persist(person);
            actorId = person.getId();
            budgetId = budgetRepository.saveAndFlush(DiscountBudget.open(DiscountBudgetLine.CAMPAIGNS,
                    new DiscountBudgetPeriod(2030 + NEXT_YEAR.getAndIncrement()), ars("1000.00"), actorId, LocalDateTime.now())).getId();
        });
    }

    private static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private Long record(DiscountBudgetEntryType type, String amount, boolean exception, String reason) {
        return ledger.record(new RecordDiscountBudgetEntryCommand(budgetId, type, ars(amount), exception, reason, actorId));
    }

    private DiscountBudgetTotals totals() {
        return totalsQuery.forBudget(budgetId, ars("1000.00"));
    }

    @Test
    void reservationWithinTheBalanceIsRecordedAndReducesTheRemaining() {
        record(DiscountBudgetEntryType.RESERVATION, "400.00", false, null);

        DiscountBudgetTotals totals = totals();
        assertThat(totals.reserved()).isEqualTo(ars("400.00"));
        assertThat(totals.consumed()).isEqualTo(ars("0.00"));
        assertThat(totals.remaining()).isEqualTo(ars("600.00"));
    }

    @Test
    void remainingAlwaysEqualsTheLimitMinusReservedMinusConsumed() {
        record(DiscountBudgetEntryType.RESERVATION, "500.00", false, null);
        record(DiscountBudgetEntryType.CONSUMPTION, "200.00", false, null);
        record(DiscountBudgetEntryType.RELEASE, "100.00", false, null);
        record(DiscountBudgetEntryType.RESERVATION, "300.00", false, null);

        DiscountBudgetTotals totals = totals();
        assertThat(totals.reserved()).isEqualTo(ars("500.00"));
        assertThat(totals.consumed()).isEqualTo(ars("200.00"));
        assertThat(totals.remaining()).isEqualTo(ars("1000.00").minus(totals.reserved()).minus(totals.consumed()));
        assertThat(totals.remaining()).isEqualTo(ars("300.00"));
    }

    @Test
    void reservationThatReachesEightyPercentIsRecordedAndTheBudgetShowsWarning() {
        record(DiscountBudgetEntryType.RESERVATION, "700.00", false, null);

        record(DiscountBudgetEntryType.RESERVATION, "100.00", false, null);

        DiscountBudgetTotals totals = totals();
        assertThat(totals.reserved()).isEqualTo(ars("800.00"));
        assertThat(totals.usageLevel()).isEqualTo(DiscountBudgetUsageLevel.WARNING);
    }

    @Test
    void reservationAtTheCeilingIsRejectedWithTheCeilingReachedCode() {
        record(DiscountBudgetEntryType.RESERVATION, "1000.00", false, null);

        assertThatThrownBy(() -> record(DiscountBudgetEntryType.RESERVATION, "0.01", false, null))
                .isInstanceOf(DiscountBudgetCeilingReachedException.class);
        assertThat(ErrorCodeResponse.codeOf(DiscountBudgetCeilingReachedException.class)).isEqualTo("DISCOUNT_BUDGET_CEILING_REACHED");
    }

    @Test
    void reservationBiggerThanTheBalanceIsRejectedAndNothingIsRecorded() {
        record(DiscountBudgetEntryType.RESERVATION, "900.00", false, null);

        assertThatThrownBy(() -> record(DiscountBudgetEntryType.RESERVATION, "100.01", false, null))
                .isInstanceOf(DiscountBudgetCeilingReachedException.class);

        assertThat(totals().reserved()).isEqualTo(ars("900.00"));
        assertThat(jdbc.queryForObject("select count(*) from discount_budget_entry where budget_id = ?", Long.class,
                budgetId)).isEqualTo(1L);
    }

    @Test
    void exceptionAboveTheBalanceIsRecordedOutsideTheBudgetWithItsReason() {
        record(DiscountBudgetEntryType.RESERVATION, "900.00", false, null);

        record(DiscountBudgetEntryType.RESERVATION, "250.00", true, "Beca para un caso especial");

        DiscountBudgetTotals totals = totals();
        assertThat(totals.exceeded()).isEqualTo(ars("250.00"));
        assertThat(totals.reserved()).isEqualTo(ars("900.00"));
        assertThat(totals.remaining()).isEqualTo(ars("100.00"));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'DISCOUNT_BUDGET_ENTRY_RECORDED'"
                + " and reason = 'Beca para un caso especial'", Long.class)).isEqualTo(1L);
    }

    @Test
    void exceptionWithoutReasonOrThatFitsInTheBalanceIsRejected() {
        assertThatThrownBy(() -> record(DiscountBudgetEntryType.RESERVATION, "1500.00", true, "  "))
                .isInstanceOf(DiscountBudgetExceptionReasonRequiredException.class);
        assertThatThrownBy(() -> record(DiscountBudgetEntryType.RESERVATION, "100.00", true, "No hace falta"))
                .isInstanceOf(DiscountBudgetExceptionNotNeededException.class);
    }

    @Test
    void releaseAndConsumptionCannotExceedWhatIsHeld() {
        record(DiscountBudgetEntryType.RESERVATION, "300.00", false, null);

        assertThatThrownBy(() -> record(DiscountBudgetEntryType.RELEASE, "300.01", false, null))
                .isInstanceOf(DiscountBudgetEntryExceedsHeldException.class);
        assertThatThrownBy(() -> record(DiscountBudgetEntryType.CONSUMPTION, "300.01", false, null))
                .isInstanceOf(DiscountBudgetEntryExceedsHeldException.class);
        assertThatThrownBy(() -> record(DiscountBudgetEntryType.RELEASE, "10.00", true, null))
                .isInstanceOf(DiscountBudgetEntryExceedsHeldException.class);
    }

    @Test
    void exceptionReservationCanBeConsumedWithoutChangingWhatIsExceeded() {
        record(DiscountBudgetEntryType.RESERVATION, "1200.00", true, "Se pasa del tope");

        record(DiscountBudgetEntryType.CONSUMPTION, "1200.00", true, null);

        DiscountBudgetTotals totals = totals();
        assertThat(totals.exceeded()).isEqualTo(ars("1200.00"));
        assertThat(totals.exceptionHeld()).isEqualTo(ars("0.00"));
        assertThat(totals.remaining()).isEqualTo(ars("1000.00"));
    }

    @Test
    void invalidAmountsCurrenciesAndBudgetsAreRejected() {
        assertThatThrownBy(() -> record(DiscountBudgetEntryType.RESERVATION, "0.00", false, null))
                .isInstanceOf(DiscountBudgetEntryAmountInvalidException.class);
        assertThatThrownBy(() -> ledger.record(new RecordDiscountBudgetEntryCommand(budgetId,
                DiscountBudgetEntryType.RESERVATION, Money.of(new BigDecimal("10.00"), Currency.USD), false, null, actorId)))
                .isInstanceOf(DiscountBudgetCurrencyMismatchException.class);
        assertThatThrownBy(() -> ledger.record(new RecordDiscountBudgetEntryCommand(budgetId + 1000,
                DiscountBudgetEntryType.RESERVATION, ars("10.00"), false, null, actorId)))
                .isInstanceOf(DiscountBudgetNotFoundException.class);
    }

    @Test
    void twoSimultaneousReservationsThatTogetherExceedTheBalanceLetOnlyOneIn() throws Exception {
        record(DiscountBudgetEntryType.RESERVATION, "300.00", false, null);
        int contenders = 2;
        ExecutorService pool = Executors.newFixedThreadPool(contenders);
        CountDownLatch ready = new CountDownLatch(contenders);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Object>> reservations = new ArrayList<>();
        for (int index = 0; index < contenders; index++) {
            reservations.add(() -> {
                ready.countDown();
                start.await();
                try {
                    record(DiscountBudgetEntryType.RESERVATION, "500.00", false, null);
                    return "entered";
                } catch (DiscountBudgetCeilingReachedException rejected) {
                    return rejected;
                }
            });
        }
        List<Future<Object>> futures = new ArrayList<>();
        for (Callable<Object> reservation : reservations) {
            futures.add(pool.submit(reservation));
        }
        ready.await();
        start.countDown();
        List<Object> outcomes = new ArrayList<>();
        for (Future<Object> future : futures) {
            outcomes.add(future.get());
        }
        pool.shutdown();

        assertThat(outcomes.stream().filter("entered"::equals)).hasSize(1);
        assertThat(outcomes.stream().filter(DiscountBudgetCeilingReachedException.class::isInstance)).hasSize(1);
        DiscountBudgetTotals totals = totals();
        assertThat(totals.reserved()).isEqualTo(ars("800.00"));
        assertThat(totals.remaining()).isEqualTo(ars("200.00"));
    }
}
