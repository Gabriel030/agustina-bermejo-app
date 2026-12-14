package com.red_escuela.backend.crm.budget.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.crm.budget.entity.DiscountBudget;
import com.red_escuela.backend.crm.budget.entity.DiscountBudgetEntry;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetCurrencyMismatchException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetEntryAmountInvalidException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetEntryExceedsHeldException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetExceptionNotNeededException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetExceptionReasonRequiredException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetInsufficientBalanceException;
import com.red_escuela.backend.crm.budget.exception.DiscountBudgetNotFoundException;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetEntryRepository;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetRepository;
import com.red_escuela.backend.crm.budget.repository.DiscountBudgetTotalsQuery;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class DiscountBudgetLedger {

    private final DiscountBudgetRepository budgetRepository;
    private final DiscountBudgetEntryRepository entryRepository;
    private final DiscountBudgetTotalsQuery totalsQuery;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DiscountBudgetLedger(DiscountBudgetRepository budgetRepository, DiscountBudgetEntryRepository entryRepository,
                                DiscountBudgetTotalsQuery totalsQuery, AuditTrail auditTrail, Clock clock) {
        this.budgetRepository = budgetRepository;
        this.entryRepository = entryRepository;
        this.totalsQuery = totalsQuery;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public Long record(RecordDiscountBudgetEntryCommand command) {
        DiscountBudget budget = budgetRepository.findLockedById(command.budgetId())
                .orElseThrow(() -> new DiscountBudgetNotFoundException(command.budgetId()));
        Money amount = command.amount();
        if (amount.currency() != budget.getLimit().currency()) {
            throw new DiscountBudgetCurrencyMismatchException();
        }
        if (amount.isNegative() || amount.isZero()) {
            throw new DiscountBudgetEntryAmountInvalidException();
        }
        DiscountBudgetTotals totals = totalsQuery.forBudget(budget.getId(), budget.getLimit());
        if (command.type() == DiscountBudgetEntryType.RESERVATION) {
            requireReservationAllowed(command, totals);
        } else {
            requireWithinHeld(command, totals);
        }
        DiscountBudgetEntry entry = entryRepository.saveAndFlush(DiscountBudgetEntry.record(budget.getId(),
                command.type(), command.exception(), amount, normalizedReason(command.reason()),
                command.actorPersonId(), LocalDateTime.now(clock)));
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_BUDGET_ENTRY_RECORDED,
                AuditEntityType.DISCOUNT_BUDGET_ENTRY, entry.getId(), null, entry.auditSnapshot(), entry.getReason()));
        return entry.getId();
    }

    private static void requireReservationAllowed(RecordDiscountBudgetEntryCommand command, DiscountBudgetTotals totals) {
        boolean fits = !command.amount().isGreaterThan(totals.remaining());
        if (command.exception()) {
            if (command.reason() == null || command.reason().isBlank()) {
                throw new DiscountBudgetExceptionReasonRequiredException();
            }
            if (fits) {
                throw new DiscountBudgetExceptionNotNeededException();
            }
            return;
        }
        if (!fits) {
            throw new DiscountBudgetInsufficientBalanceException();
        }
    }

    private static void requireWithinHeld(RecordDiscountBudgetEntryCommand command, DiscountBudgetTotals totals) {
        Money held = command.exception() ? totals.exceptionHeld() : totals.reserved();
        if (command.amount().isGreaterThan(held)) {
            throw new DiscountBudgetEntryExceedsHeldException();
        }
    }

    private static String normalizedReason(String reason) {
        return reason == null || reason.isBlank() ? null : reason.trim();
    }
}
