package com.red_escuela.backend.billing.payment.operation;

import com.red_escuela.backend.billing.account.domain.PaymentAllocation;
import com.red_escuela.backend.billing.account.domain.StudentCurrentAccount;
import com.red_escuela.backend.billing.account.exception.PaymentAllocationNotFoundException;
import com.red_escuela.backend.billing.account.repository.StudentCurrentAccountRepository;
import com.red_escuela.backend.billing.account.service.CurrentAccountAllocationService;
import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.events.PaymentAllocationReversedEvent;
import com.red_escuela.backend.billing.operation.BillingOperation;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.payment.policy.PaymentRejectionCheck;
import com.red_escuela.backend.billing.payment.policy.PaymentReviewRejections;
import com.red_escuela.backend.shared.domain.policy.PolicySet;
import com.red_escuela.backend.shared.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UndoAccountCreditAllocationOperation implements BillingOperation<UndoAccountCreditAllocationCommand, UndoneAccountCreditAllocation> {
    private static final Logger log = LoggerFactory.getLogger(UndoAccountCreditAllocationOperation.class);

    private final StudentCurrentAccountService accountService;
    private final StudentCurrentAccountRepository accounts;
    private final CurrentAccountAllocationService allocationService;
    private final ReversedInvoiceGracePeriods gracePeriods;
    private final PolicySet<PaymentRejectionCheck> reasonPolicies;

    public UndoAccountCreditAllocationOperation(StudentCurrentAccountService accountService, StudentCurrentAccountRepository accounts,
                                                CurrentAccountAllocationService allocationService, ReversedInvoiceGracePeriods gracePeriods,
                                                PolicySet<PaymentRejectionCheck> paymentRejectionReasonPolicySet) {
        this.accountService = accountService;
        this.accounts = accounts;
        this.allocationService = allocationService;
        this.gracePeriods = gracePeriods;
        this.reasonPolicies = paymentRejectionReasonPolicySet;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.UNDO_ACCOUNT_CREDIT_ALLOCATION;
    }

    @Override
    public Class<UndoAccountCreditAllocationCommand> contextType() {
        return UndoAccountCreditAllocationCommand.class;
    }

    @Override
    public List<String> validationMoments() {
        return List.of(reasonPolicies.moment());
    }

    @Override
    public List<Class<? extends DomainEvent>> publishedEventTypes() {
        return List.of(PaymentAllocationReversedEvent.class);
    }

    @Override
    public void requireValidContext(UndoAccountCreditAllocationCommand command) {
        reasonPolicies.evaluateRulesUntilFirstViolation(new PaymentRejectionCheck(command.reason())).throwIfDenied(PaymentReviewRejections::rejectionOf);
    }

    @Override
    public UndoneAccountCreditAllocation processOperation(UndoAccountCreditAllocationCommand command) {
        PaymentAllocation allocation = allocationService.findAllocation(command.allocationId()).orElseThrow(PaymentAllocationNotFoundException::new);
        Long accountId = allocation.getStudentCurrentAccountId();
        if (!accounts.findIdsByStudentId(command.studentId()).contains(accountId)) {
            throw new PaymentAllocationNotFoundException();
        }
        StudentCurrentAccount account = accountService.lockStudentCurrentAccount(accountId);
        int gracePeriodDays = gracePeriods.gracePeriodDaysOf(allocation.getInvoiceId());
        PaymentAllocation reversal = allocationService.reverseAllocation(account, allocation, command.businessDate(), gracePeriodDays, command.reason(), command.actor());
        log.warn("Imputación deshecha: imputación={}, cuenta={}, factura={}, monto={}, actor={}", allocation.getId(), accountId, allocation.getInvoiceId(),
                allocation.getAmount().value().amount(), command.actor());
        return UndoneAccountCreditAllocation.of(allocation, reversal);
    }

    @Override
    public List<? extends DomainEvent> domainEventsOf(UndoAccountCreditAllocationCommand command, UndoneAccountCreditAllocation result) {
        return List.of();
    }
}
