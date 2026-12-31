package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.academicstructure.api.ProgramCohortFinder;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ProgramCohortLister {

    private final ProgramCohortFinder programCohortFinder;

    public ProgramCohortLister(ProgramCohortFinder programCohortFinder) {
        this.programCohortFinder = programCohortFinder;
    }

    public List<ProgramCohortView> listForTemplate(Long templateId) {
        return programCohortFinder.findViewsByTemplateId(templateId);
    }
}
