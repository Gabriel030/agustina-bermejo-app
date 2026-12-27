package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.account.domain.AllocationWithUndoDate;
import com.red_escuela.backend.billing.account.service.CurrentAccountAllocationService;
import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.service.InvoiceAllocationQueryService;
import com.red_escuela.backend.billing.payment.domain.AccountCreditAllocationHistoryEntry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class StudentAllocationHistoryReader {
    private static final Comparator<AccountCreditAllocationHistoryEntry> NEWEST_FIRST = Comparator
            .comparing(AccountCreditAllocationHistoryEntry::allocatedOn).thenComparing(AccountCreditAllocationHistoryEntry::allocationId).reversed();

    private final StudentCurrentAccountService accountService;
    private final CurrentAccountAllocationService allocationService;
    private final InvoiceAllocationQueryService invoiceQueries;

    public StudentAllocationHistoryReader(StudentCurrentAccountService accountService, CurrentAccountAllocationService allocationService,
                                          InvoiceAllocationQueryService invoiceQueries) {
        this.accountService = accountService;
        this.allocationService = allocationService;
        this.invoiceQueries = invoiceQueries;
    }

    @Transactional(readOnly = true)
    public List<AccountCreditAllocationHistoryEntry> listAllocationsOfStudentNewestFirst(Long studentId) {
        List<AllocationWithUndoDate> allocations = accountService.findStudentCurrentAccountIds(studentId).stream()
                .flatMap(accountId -> allocationService.listAllocationsWithUndoDateNewestFirst(accountId).stream()).toList();
        Map<Long, Invoice> invoicesById = invoicesOf(allocations);
        return allocations.stream()
                .map(allocationWithUndoDate -> AccountCreditAllocationHistoryEntry.of(allocationWithUndoDate, invoicesById.get(allocationWithUndoDate.allocation().getInvoiceId())))
                .sorted(NEWEST_FIRST)
                .toList();
    }

    private Map<Long, Invoice> invoicesOf(List<AllocationWithUndoDate> allocations) {
        List<Long> invoiceIds = allocations.stream().map(allocationWithUndoDate -> allocationWithUndoDate.allocation().getInvoiceId()).distinct().toList();
        return invoiceQueries.findInvoicesByIds(invoiceIds).stream().collect(Collectors.toMap(Invoice::getId, Function.identity()));
    }
}
