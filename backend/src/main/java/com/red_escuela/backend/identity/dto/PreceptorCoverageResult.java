package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;

import java.util.List;

public record PreceptorCoverageResult(PreceptorCoverage coverage, PreceptorCoveragePhase phase, String holderName,
                                      String replacementName, List<Long> subjectSectionIds, List<Long> courseSectionIds,
                                      List<Long> programCohortIds,
                                      List<PreceptorCoverageTargetSummary> subjectSections,
                                      List<PreceptorCoverageTargetSummary> courseSections,
                                      List<PreceptorCoverageTargetSummary> programCohorts) {
}
