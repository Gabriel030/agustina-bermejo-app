package com.red_escuela.backend.billing.cohort.operation;

import com.red_escuela.backend.billing.operation.DirectorApprovable;

import java.time.LocalDate;
import java.util.Objects;

public record ChangeEnrollmentBillingTemplateCommand(Long programEnrollmentId, Long newTemplateId, Long requestedByPersonId, boolean requestedByDirector)
        implements DirectorApprovable {

    public ChangeEnrollmentBillingTemplateCommand {
        Objects.requireNonNull(programEnrollmentId, "programEnrollmentId");
        Objects.requireNonNull(newTemplateId, "newTemplateId");
        Objects.requireNonNull(requestedByPersonId, "requestedByPersonId");
    }

    @Override
    public String authorizationReason() {
        return "Cambio de la plantilla de cobro " + newTemplateId + " de la inscripción " + programEnrollmentId;
    }

    @Override
    public LocalDate authorizationExpiresOn() {
        return null;
    }
}
