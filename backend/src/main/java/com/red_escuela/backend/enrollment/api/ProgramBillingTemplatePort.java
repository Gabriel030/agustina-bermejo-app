package com.red_escuela.backend.enrollment.api;

public interface ProgramBillingTemplatePort {

    void requireTemplateOfProgram(Long templateId, Long programId);
}
