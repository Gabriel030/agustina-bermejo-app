package com.red_escuela.backend.billing.note.domain;

import java.util.List;
import java.util.Objects;

public record CancelMonthlyRunInvoicesCommand(Long monthlyInvoiceRunId, Long previewId, List<Long> invoiceIds, String reason, Long requestedByPersonId) {

    public CancelMonthlyRunInvoicesCommand {
        Objects.requireNonNull(monthlyInvoiceRunId, "monthlyInvoiceRunId");
        Objects.requireNonNull(previewId, "previewId");
        Objects.requireNonNull(requestedByPersonId, "requestedByPersonId");
        invoiceIds = invoiceIds == null ? List.of() : List.copyOf(invoiceIds);
        if (invoiceIds.isEmpty()) {
            throw new IllegalArgumentException("A monthly run cancellation needs at least one invoice");
        }
    }
}
