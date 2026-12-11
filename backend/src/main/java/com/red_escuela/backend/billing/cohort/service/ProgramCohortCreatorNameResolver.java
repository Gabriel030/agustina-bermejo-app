package com.red_escuela.backend.billing.cohort.service;

import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.billing.dto.ProgramCohortResponse;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ProgramCohortCreatorNameResolver {

    private final PersonNameFinder personNameFinder;

    public ProgramCohortCreatorNameResolver(PersonNameFinder personNameFinder) {
        this.personNameFinder = personNameFinder;
    }

    public ProgramCohortResponse.CohortWithCreator attachCreatorName(ProgramCohortView cohort) {
        return attachCreatorNames(List.of(cohort)).getFirst();
    }

    public List<ProgramCohortResponse.CohortWithCreator> attachCreatorNames(List<ProgramCohortView> cohorts) {
        Map<Long, String> creatorNames = personNameFinder.findFullNamesByPersonId(
                cohorts.stream().map(ProgramCohortView::createdByPersonId).distinct().toList());
        return cohorts.stream()
                .map(cohort -> new ProgramCohortResponse.CohortWithCreator(cohort, creatorNames.get(cohort.createdByPersonId())))
                .toList();
    }
}
