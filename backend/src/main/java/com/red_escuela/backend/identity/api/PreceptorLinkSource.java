package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.shared.scope.DataScopeLinkSource;
import com.red_escuela.backend.shared.scope.DataScopeLinks;
import org.springframework.stereotype.Component;

@Component
public class PreceptorLinkSource implements DataScopeLinkSource {

    private final PreceptorScopeFinder preceptorScopeFinder;

    public PreceptorLinkSource(PreceptorScopeFinder preceptorScopeFinder) {
        this.preceptorScopeFinder = preceptorScopeFinder;
    }

    @Override
    public DataScopeLinks linksOf(Long personId) {
        return new DataScopeLinks(
                preceptorScopeFinder.assignedSubjectSectionIds(personId),
                preceptorScopeFinder.assignedCourseSectionIds(personId),
                preceptorScopeFinder.assignedProgramCohortIds(personId));
    }
}
