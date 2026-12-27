package com.red_escuela.backend.billing.account.service;

import com.red_escuela.backend.billing.account.domain.AccountCreditAllocationResult;
import com.red_escuela.backend.billing.account.domain.PaymentAllocation;
import com.red_escuela.backend.billing.payment.domain.AccountCreditAllocationHistoryEntry;
import com.red_escuela.backend.billing.payment.operation.UndoAccountCreditAllocationCommand;
import com.red_escuela.backend.billing.payment.operation.UndoAccountCreditAllocationOperation;
import com.red_escuela.backend.billing.payment.service.StudentAllocationHistoryReader;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.shared.domain.Currency;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static com.red_escuela.backend.billing.account.domain.AccountTestData.ars;
import static com.red_escuela.backend.billing.invoice.domain.InvoiceTestData.ACTOR;
import static org.assertj.core.api.Assertions.assertThat;

class StudentAllocationHistoryReaderIT extends AbstractCurrentAccountIT {

    private static final LocalDate TODAY = LocalDate.of(2027, 4, 20);
    private static final LocalDate UNDONE_ON = LocalDate.of(2027, 4, 22);

    @Autowired
    private CurrentAccountAllocationService allocationService;
    @Autowired
    private UndoAccountCreditAllocationOperation undoOperation;
    @Autowired
    private StudentAllocationHistoryReader reader;

    private Long studentId;
    private Long accountId;

    @BeforeEach
    void openAccount() {
        studentId = newStudentId();
        accountId = newAccountId(studentId, Currency.ARS);
    }

    private PaymentAllocation allocateCreditToANewInvoice(String amount, LocalDate allocatedOn) {
        issueAdministrativeFeeWithLedgerDebit(accountId, amount, LocalDate.of(2027, 5, 10));
        inTransaction(() -> {
            service.recordPaymentReceivedCredit(service.lockStudentCurrentAccount(accountId), BillingTestFixtures.seedApprovedPaymentRow(accountId, ars(amount)),
                    ars(amount), allocatedOn, "Pago");
            return null;
        });
        AccountCreditAllocationResult result = inTransaction(() -> allocationService.allocateAccountCreditToOldestInvoices(service.lockStudentCurrentAccount(accountId),
                allocatedOn, ACTOR));
        return result.allocations().get(0);
    }

    private void undo(PaymentAllocation allocation) {
        UndoAccountCreditAllocationCommand command = new UndoAccountCreditAllocationCommand(studentId, allocation.getId(), "Imputada a la factura equivocada", UNDONE_ON, ACTOR);
        inTransaction(() -> {
            undoOperation.requireValidContext(command);
            return undoOperation.processOperation(command);
        });
    }

    private List<AccountCreditAllocationHistoryEntry> history() {
        return reader.listAllocationsOfStudentNewestFirst(studentId);
    }

    @Test
    void aStudentWithoutAllocationsHasAnEmptyHistory() {
        assertThat(history()).isEmpty();
    }

    @Test
    void aCurrentAllocationShowsItsInvoiceNumberConceptAndAmountAndIsNotUndone() {
        PaymentAllocation allocation = allocateCreditToANewInvoice("80000.00", TODAY);

        assertThat(history()).singleElement().satisfies(entry -> {
            assertThat(entry.allocationId()).isEqualTo(allocation.getId());
            assertThat(entry.invoiceId()).isEqualTo(allocation.getInvoiceId());
            assertThat(entry.invoiceNumber()).matches("F-\\d{8}");
            assertThat(entry.invoiceConcept()).isNotBlank();
            assertThat(entry.amount()).isEqualTo(ars("80000.00").value());
            assertThat(entry.allocatedOn()).isEqualTo(TODAY);
            assertThat(entry.undoneOn()).isEmpty();
        });
    }

    @Test
    void anUndoneAllocationIsListedOnceWithTheDateItWasUndoneAndItsReversalRowIsNotListed() {
        PaymentAllocation allocation = allocateCreditToANewInvoice("80000.00", TODAY);
        undo(allocation);

        assertThat(history()).singleElement().satisfies(entry -> {
            assertThat(entry.allocationId()).isEqualTo(allocation.getId());
            assertThat(entry.undoneOn()).contains(UNDONE_ON);
        });
    }

    @Test
    void allocationsAreListedNewestFirst() {
        PaymentAllocation older = allocateCreditToANewInvoice("50000.00", TODAY);
        PaymentAllocation newer = allocateCreditToANewInvoice("30000.00", TODAY.plusDays(1));

        assertThat(history()).extracting(AccountCreditAllocationHistoryEntry::allocationId).containsExactly(newer.getId(), older.getId());
    }

    @Test
    void anotherStudentsAllocationsAreNotListed() {
        allocateCreditToANewInvoice("80000.00", TODAY);

        assertThat(reader.listAllocationsOfStudentNewestFirst(newStudentId())).isEmpty();
    }
}
