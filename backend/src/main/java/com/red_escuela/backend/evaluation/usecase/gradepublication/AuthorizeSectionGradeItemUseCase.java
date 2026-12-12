package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;

public interface AuthorizeSectionGradeItemUseCase {
    PublishedGradesSummary authorizeProgram(AuthorizeSectionGradeItemCommand command);

    PublishedGradesSummary authorizeCourse(AuthorizeSectionGradeItemCommand command);
}
