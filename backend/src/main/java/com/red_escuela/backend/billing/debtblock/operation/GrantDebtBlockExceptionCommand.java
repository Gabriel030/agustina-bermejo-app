package com.red_escuela.backend.billing.debtblock.operation;

import com.red_escuela.backend.billing.operation.DirectorApprovable;
import com.red_escuela.backend.shared.module.DebtBlockContext;

import java.time.LocalDate;
import java.util.Objects;

public record GrantDebtBlockExceptionCommand(Long studentId, DebtBlockContext context, Long termId, String reason, Long requestedByPersonId,
                                             boolean requestedByDirector) implements DirectorApprovable {

    public GrantDebtBlockExceptionCommand {
        Objects.requireNonNull(studentId, "studentId");
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(termId, "termId");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(requestedByPersonId, "requestedByPersonId");
    }

    @Override
    public String authorizationReason() {
        return reason;
    }

    @Override
    public LocalDate authorizationExpiresOn() {
        return null;
    }
}
