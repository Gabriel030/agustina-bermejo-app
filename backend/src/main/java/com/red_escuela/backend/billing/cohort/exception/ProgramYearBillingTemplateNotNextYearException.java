package com.red_escuela.backend.billing.cohort.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class ProgramYearBillingTemplateNotNextYearException extends ConflictException {
    public ProgramYearBillingTemplateNotNextYearException(Long templateId) {
        super("Program year billing template " + templateId + " is not the template of the billing year that follows the one of this enrollment");
    }
}
