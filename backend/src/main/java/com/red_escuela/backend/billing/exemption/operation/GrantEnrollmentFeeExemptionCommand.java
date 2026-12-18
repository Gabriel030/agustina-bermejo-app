package com.red_escuela.backend.billing.exemption.operation;

import com.red_escuela.backend.billing.operation.DirectorApprovable;
import com.red_escuela.backend.billing.operation.ResumedFromAuthorizationRequest;

import java.time.LocalDate;
import java.util.Objects;

public record GrantEnrollmentFeeExemptionCommand(Long programEnrollmentId, Long templateId, int slot, String reason, Long requestedByPersonId,
                                                 boolean requestedByDirector, Long authorizationRequestId)
        implements DirectorApprovable, ResumedFromAuthorizationRequest<GrantEnrollmentFeeExemptionCommand> {

    public GrantEnrollmentFeeExemptionCommand {
        Objects.requireNonNull(programEnrollmentId, "programEnrollmentId");
        Objects.requireNonNull(templateId, "templateId");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(requestedByPersonId, "requestedByPersonId");
    }

    public static GrantEnrollmentFeeExemptionCommand byPerson(Long programEnrollmentId, Long templateId, int slot, String reason, Long requestedByPersonId,
                                                              boolean requestedByDirector) {
        return new GrantEnrollmentFeeExemptionCommand(programEnrollmentId, templateId, slot, reason, requestedByPersonId, requestedByDirector, null);
    }

    @Override
    public String authorizationReason() {
        return "Exención de la matrícula " + slot + " de la inscripción " + programEnrollmentId + ": " + reason.strip();
    }

    @Override
    public LocalDate authorizationExpiresOn() {
        return null;
    }

    @Override
    public GrantEnrollmentFeeExemptionCommand resumedFromAuthorizationRequest(Long authorizationRequestId) {
        return new GrantEnrollmentFeeExemptionCommand(programEnrollmentId, templateId, slot, reason, requestedByPersonId, requestedByDirector, authorizationRequestId);
    }
}
