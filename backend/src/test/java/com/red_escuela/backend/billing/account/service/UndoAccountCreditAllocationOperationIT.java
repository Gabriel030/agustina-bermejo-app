package com.red_escuela.backend.billing.account.service;

import com.red_escuela.backend.billing.account.domain.AccountCreditAllocationResult;
import com.red_escuela.backend.billing.account.domain.PaymentAllocation;
import com.red_escuela.backend.billing.account.exception.PaymentAllocationNotFoundException;
import com.red_escuela.backend.billing.account.exception.PaymentAllocationRejectedException;
import com.red_escuela.backend.billing.invariant.BillingInvariantChecker;
import com.red_escuela.backend.billing.payment.exception.PaymentRejectionReasonRequiredException;
import com.red_escuela.backend.billing.payment.operation.UndoAccountCreditAllocationCommand;
import com.red_escuela.backend.billing.payment.operation.UndoAccountCreditAllocationOperation;
import com.red_escuela.backend.billing.payment.operation.UndoneAccountCreditAllocation;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.shared.domain.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.red_escuela.backend.billing.account.domain.AccountTestData.ars;
import static com.red_escuela.backend.billing.invoice.domain.InvoiceTestData.ACTOR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-094")
class UndoAccountCreditAllocationOperationIT extends AbstractCurrentAccountIT {

    private static final LocalDate TODAY = LocalDate.of(2027, 4, 20);
    private static final String REASON = "Se imputó a la factura equivocada";

    @Autowired
    private CurrentAccountAllocationService allocationService;
    @Autowired
    private UndoAccountCreditAllocationOperation operation;

    private BillingInvariantChecker invariants;
    private Long studentId;
    private Long accountId;

    @BeforeEach
    void openAccountAndStartInvariants() {
        invariants = BillingInvariantChecker.startingNow(jdbc);
        studentId = newStudentId();
        accountId = newAccountId(studentId, Currency.ARS);
    }

    private PaymentAllocation allocateCreditToANewInvoice() {
        Long invoiceId = issueAdministrativeFeeWithLedgerDebit(accountId, "80000.00", LocalDate.of(2027, 5, 10));
        inTransaction(() -> {
            service.recordPaymentReceivedCredit(service.lockStudentCurrentAccount(accountId), BillingTestFixtures.seedApprovedPaymentRow(accountId, ars("80000.00")),
                    ars("80000.00"), TODAY, "Pago");
            return null;
        });
        AccountCreditAllocationResult result = inTransaction(() -> allocationService.allocateAccountCreditToOldestInvoices(service.lockStudentCurrentAccount(accountId), TODAY, ACTOR));
        PaymentAllocation allocation = result.allocations().get(0);
        assertThat(allocation.getInvoiceId()).isEqualTo(invoiceId);
        return allocation;
    }

    private UndoneAccountCreditAllocation undo(Long forStudentId, Long allocationId, String reason) {
        UndoAccountCreditAllocationCommand command = new UndoAccountCreditAllocationCommand(forStudentId, allocationId, reason, TODAY, ACTOR);
        return inTransaction(() -> {
            operation.requireValidContext(command);
            return operation.processOperation(command);
        });
    }

    private String paymentStatusOf(Long invoiceId) {
        return jdbc.queryForObject("select payment_status from invoice where id = ?", String.class, invoiceId);
    }

    private BigDecimal unallocatedCredit() {
        return jdbc.queryForObject("select unallocated_credit_amount from student_current_account where id = ?", BigDecimal.class, accountId);
    }

    private List<Map<String, Object>> reversalRowsOf(Long allocationId) {
        return jdbc.queryForList("select reason, actor_person_id, actor_process from payment_allocation where reverses_allocation_id = ?", allocationId);
    }

    @Test
    void undoingAnAllocationReopensTheInvoiceReturnsTheCreditAndRecordsReasonAndActor() {
        PaymentAllocation allocation = allocateCreditToANewInvoice();
        assertThat(paymentStatusOf(allocation.getInvoiceId())).isEqualTo("PAID");
        assertThat(unallocatedCredit()).isEqualByComparingTo("0.00");

        UndoneAccountCreditAllocation undone = undo(studentId, allocation.getId(), REASON);

        assertThat(undone.allocationId()).isEqualTo(allocation.getId());
        assertThat(undone.invoiceId()).isEqualTo(allocation.getInvoiceId());
        assertThat(paymentStatusOf(allocation.getInvoiceId())).isNotEqualTo("PAID");
        assertThat(unallocatedCredit()).isEqualByComparingTo("80000.00");
        assertThat(reversalRowsOf(allocation.getId())).singleElement().satisfies(row -> assertThat(row.get("reason")).isEqualTo(REASON));
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void anAllocationAlreadyUndoneCannotBeUndoneAgain() {
        PaymentAllocation allocation = allocateCreditToANewInvoice();
        undo(studentId, allocation.getId(), REASON);

        assertThatThrownBy(() -> undo(studentId, allocation.getId(), REASON)).isInstanceOf(PaymentAllocationRejectedException.class);
        assertThat(reversalRowsOf(allocation.getId())).hasSize(1);
    }

    @Test
    void theReversalOfAnAllocationCannotBeUndone() {
        PaymentAllocation allocation = allocateCreditToANewInvoice();
        UndoneAccountCreditAllocation undone = undo(studentId, allocation.getId(), REASON);

        assertThatThrownBy(() -> undo(studentId, undone.reversalId(), REASON)).isInstanceOf(PaymentAllocationRejectedException.class);
    }

    @Test
    void anAllocationOfAnotherStudentIsNotFoundAndNothingChanges() {
        PaymentAllocation allocation = allocateCreditToANewInvoice();
        Long otherStudentId = newStudentId();
        newAccountId(otherStudentId, Currency.ARS);

        assertThatThrownBy(() -> undo(otherStudentId, allocation.getId(), REASON)).isInstanceOf(PaymentAllocationNotFoundException.class);

        assertThat(paymentStatusOf(allocation.getInvoiceId())).isEqualTo("PAID");
        assertThat(reversalRowsOf(allocation.getId())).isEmpty();
    }

    @Test
    void anUnknownAllocationIsNotFound() {
        assertThatThrownBy(() -> undo(studentId, 999_999_999L, REASON)).isInstanceOf(PaymentAllocationNotFoundException.class);
    }

    @Test
    void aBlankReasonIsRejectedAndNothingChanges() {
        PaymentAllocation allocation = allocateCreditToANewInvoice();

        assertThatThrownBy(() -> undo(studentId, allocation.getId(), "  ")).isInstanceOf(PaymentRejectionReasonRequiredException.class);

        assertThat(paymentStatusOf(allocation.getInvoiceId())).isEqualTo("PAID");
        assertThat(reversalRowsOf(allocation.getId())).isEmpty();
    }
}
