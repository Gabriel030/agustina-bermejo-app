package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import com.red_escuela.backend.enrollment.api.ProgramBillingTemplatePort;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.api.ProgramYearBillingTemplateMismatchException;
import com.red_escuela.backend.enrollment.api.ProgramYearBillingTemplateNotFoundException;
import org.springframework.stereotype.Component;

@Component
public class ProgramBillingTemplatePortAdapter implements ProgramBillingTemplatePort {

    private final ProgramYearBillingTemplateRepository templateRepository;

    public ProgramBillingTemplatePortAdapter(ProgramYearBillingTemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Override
    public void assignCurrentTemplateOfSameProgram(ProgramEnrollment enrollment, Long templateId) {
        ProgramYearBillingTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new ProgramYearBillingTemplateNotFoundException(templateId));
        if (!template.getProgram().getId().equals(enrollment.getProgram().getId())) {
            throw new ProgramYearBillingTemplateMismatchException(templateId);
        }
        enrollment.setCurrentBillingTemplateId(template.getId());
    }
}
