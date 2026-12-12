package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;

public interface SubmitSectionGradeItemForAuthorizationUseCase {
    PublishedGradesSummary submitProgram(PublishSectionGradeItemCommand command);

    PublishedGradesSummary submitCourse(PublishSectionGradeItemCommand command);
}
