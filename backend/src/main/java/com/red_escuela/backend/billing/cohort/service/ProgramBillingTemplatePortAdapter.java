package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import com.red_escuela.backend.enrollment.api.ProgramBillingTemplatePort;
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
    public void requireTemplateOfProgram(Long templateId, Long programId) {
        ProgramYearBillingTemplate template = templateRepository.findById(templateId)
                .orElseThrow(() -> new ProgramYearBillingTemplateNotFoundException(templateId));
        if (!template.getProgram().getId().equals(programId)) {
            throw new ProgramYearBillingTemplateMismatchException(templateId);
        }
    }
}
