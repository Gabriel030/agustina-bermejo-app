package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.ReturnGradeItemRequest;

public record ReturnSectionGradeItemCommand(Long sectionId, Long actorPersonId, ReturnGradeItemRequest request) {
}
