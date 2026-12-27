package com.red_escuela.backend.billing.payment.operation;

import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;

import java.time.LocalDate;
import java.util.Objects;

public record UndoAccountCreditAllocationCommand(Long studentId, Long allocationId, String reason, LocalDate businessDate, StatusChangeActor actor) {

    public UndoAccountCreditAllocationCommand {
        Objects.requireNonNull(studentId, "studentId");
        Objects.requireNonNull(allocationId, "allocationId");
        Objects.requireNonNull(businessDate, "businessDate");
        Objects.requireNonNull(actor, "actor");
    }
}
