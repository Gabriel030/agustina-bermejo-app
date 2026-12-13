package com.red_escuela.backend.billing.exemption.operation;

import com.red_escuela.backend.billing.operation.DirectorApprovable;
import com.red_escuela.backend.billing.operation.ResumedFromAuthorizationRequest;

import java.time.LocalDate;
import java.util.Objects;

public record RevokeEnrollmentFeeExemptionCommand(Long exemptionId, String notes, Long requestedByPersonId, boolean requestedByDirector, Long authorizationRequestId)
        implements DirectorApprovable, ResumedFromAuthorizationRequest<RevokeEnrollmentFeeExemptionCommand> {

    public RevokeEnrollmentFeeExemptionCommand {
        Objects.requireNonNull(exemptionId, "exemptionId");
        Objects.requireNonNull(requestedByPersonId, "requestedByPersonId");
    }

    public static RevokeEnrollmentFeeExemptionCommand byPerson(Long exemptionId, String notes, Long requestedByPersonId, boolean requestedByDirector) {
        return new RevokeEnrollmentFeeExemptionCommand(exemptionId, notes, requestedByPersonId, requestedByDirector, null);
    }

    @Override
    public String authorizationReason() {
        return "Revocación de la exención de matrícula " + exemptionId + (notes == null || notes.isBlank() ? "" : ": " + notes.strip());
    }

    @Override
    public LocalDate authorizationExpiresOn() {
        return null;
    }

    @Override
    public RevokeEnrollmentFeeExemptionCommand resumedFromAuthorizationRequest(Long authorizationRequestId) {
        return new RevokeEnrollmentFeeExemptionCommand(exemptionId, notes, requestedByPersonId, requestedByDirector, authorizationRequestId);
    }
}
