package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.domain.LoadedGradesProfile;
import java.util.Collection;

public interface SectionEvaluationFitPort {
    EvaluationSchemeShape requireEvaluationSchemeShape(Long evaluationSchemeId);

    LoadedGradesProfile findLoadedGradesOfProgramSections(Collection<Long> sectionIds);

    boolean anyProgramSectionClosed(Collection<Long> sectionIds);
}
