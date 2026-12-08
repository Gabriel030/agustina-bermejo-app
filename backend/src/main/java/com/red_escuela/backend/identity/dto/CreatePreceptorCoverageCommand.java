package com.red_escuela.backend.identity.dto;

import java.time.LocalDate;
import java.util.List;

public record CreatePreceptorCoverageCommand(Long holderPersonId, Long replacementPersonId, LocalDate startsOn, LocalDate endsOn,
                                             List<Long> subjectSectionIds, List<Long> courseSectionIds,
                                             List<Long> programCohortIds, Long actorId) {
}
