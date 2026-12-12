package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;

public record AuthorizeSectionGradeItemCommand(Long sectionId, Long actorPersonId, PublishGradeItemRequest request) {
}
