package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.AuthorizeGradeItemsRequest;

public record AuthorizeGradeItemsCommand(Long actorPersonId, AuthorizeGradeItemsRequest request) {
}
