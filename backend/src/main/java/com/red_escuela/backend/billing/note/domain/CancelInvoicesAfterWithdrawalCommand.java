package com.red_escuela.backend.billing.note.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.red_escuela.backend.billing.operation.DirectorApprovable;
import com.red_escuela.backend.billing.operation.InvoiceTargetedRequest;
import com.red_escuela.backend.billing.operation.ResumedFromAuthorizationRequest;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public record CancelInvoicesAfterWithdrawalCommand(List<WithdrawalCancellationItem> items, LocalDate withdrawalDate, Long requestedByPersonId,
                                                   boolean requestedByDirector, Long authorizationRequestId, SystemCancellationOrigin systemOrigin)
        implements DirectorApprovable, InvoiceTargetedRequest, ResumedFromAuthorizationRequest<CancelInvoicesAfterWithdrawalCommand> {
    private static final DateTimeFormatter DAY_AND_MONTH = DateTimeFormatter.ofPattern("dd/MM");

    public CancelInvoicesAfterWithdrawalCommand {
        Objects.requireNonNull(withdrawalDate, "withdrawalDate");
        if ((requestedByPersonId == null) == (systemOrigin == null)) {
            throw new IllegalArgumentException("A withdrawal cancellation is requested either by a person or by a system process");
        }
        items = items == null ? List.of() : List.copyOf(items);
        if (items.isEmpty()) {
            throw new IllegalArgumentException("A withdrawal cancellation needs at least one invoice");
        }
        if (items.stream().map(WithdrawalCancellationItem::invoiceId).distinct().count() != items.size()) {
            throw new IllegalArgumentException("An invoice appears once in a withdrawal cancellation");
        }
    }

    public CancelInvoicesAfterWithdrawalCommand(List<WithdrawalCancellationItem> items, LocalDate withdrawalDate, Long requestedByPersonId,
                                                boolean requestedByDirector, Long authorizationRequestId) {
        this(items, withdrawalDate, requestedByPersonId, requestedByDirector, authorizationRequestId, null);
    }

    public static CancelInvoicesAfterWithdrawalCommand bySystem(WithdrawalCancellationItem item, LocalDate withdrawalDate, SystemCancellationOrigin origin) {
        return new CancelInvoicesAfterWithdrawalCommand(List.of(item), withdrawalDate, null, false, null, Objects.requireNonNull(origin, "origin"));
    }

    @Override
    public boolean requestedByDirector() {
        return requestedByDirector || systemOrigin != null;
    }

    @JsonIgnore
    public StatusChangeActor actor() {
        return systemOrigin != null ? StatusChangeActor.ofProcess(systemOrigin.processName()) : StatusChangeActor.ofPerson(requestedByPersonId);
    }

    @JsonIgnore
    public String justification() {
        return "Baja del " + withdrawalDate.format(DAY_AND_MONTH) + ": período posterior a la baja";
    }

    @Override
    public List<Long> targetedInvoiceIds() {
        return items.stream().map(WithdrawalCancellationItem::invoiceId).toList();
    }

    @Override
    public String authorizationReason() {
        return "Baja del " + withdrawalDate.format(DAY_AND_MONTH) + ": cancelación de " + items.size() + " factura(s) de períodos posteriores a la baja";
    }

    @Override
    public LocalDate authorizationExpiresOn() {
        return null;
    }

    @Override
    public CancelInvoicesAfterWithdrawalCommand resumedFromAuthorizationRequest(Long authorizationRequestId) {
        return new CancelInvoicesAfterWithdrawalCommand(items, withdrawalDate, requestedByPersonId, requestedByDirector, authorizationRequestId, systemOrigin);
    }
}
