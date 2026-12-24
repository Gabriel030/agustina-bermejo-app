package com.red_escuela.backend.billing.payment.dto;

import com.red_escuela.backend.billing.payment.domain.AccountCreditAllocationHistoryEntry;
import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record AccountCreditAllocationHistoryResponse(List<AllocationHistoryItem> allocations) {

    public static AccountCreditAllocationHistoryResponse from(List<AccountCreditAllocationHistoryEntry> entries) {
        return new AccountCreditAllocationHistoryResponse(entries.stream().map(AllocationHistoryItem::from).toList());
    }

    public record AllocationHistoryItem(Long allocationId, Long invoiceId, String invoiceNumber, String invoiceConcept, Money amount, LocalDate effectiveDate, LocalDate allocatedOn,
                       boolean undone, @Schema(nullable = true) LocalDate undoneOn) {

        static AllocationHistoryItem from(AccountCreditAllocationHistoryEntry entry) {
            return new AllocationHistoryItem(entry.allocationId(), entry.invoiceId(), entry.invoiceNumber(), entry.invoiceConcept(), entry.amount(), entry.effectiveDate(),
                    entry.allocatedOn(), entry.undoneOn().isPresent(), entry.undoneOn().orElse(null));
        }
    }
}
