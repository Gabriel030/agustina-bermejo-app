package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;

public interface ProgramBillingTemplatePort {

    void assignCurrentTemplateOfSameProgram(ProgramEnrollment enrollment, Long templateId);
}
