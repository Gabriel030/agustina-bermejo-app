package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;
import com.red_escuela.backend.evaluation.specialist.SectionGradeItemAuthorizer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AuthorizeSectionGradeItemService implements AuthorizeSectionGradeItemUseCase {

    private final SectionGradeItemAuthorizer authorizer;

    public AuthorizeSectionGradeItemService(SectionGradeItemAuthorizer authorizer) {
        this.authorizer = authorizer;
    }

    @Override
    public PublishedGradesSummary authorizeProgram(AuthorizeSectionGradeItemCommand command) {
        return authorizer.authorizeProgramSection(command.sectionId(), command.actorPersonId(), command.request());
    }

    @Override
    public PublishedGradesSummary authorizeCourse(AuthorizeSectionGradeItemCommand command) {
        return authorizer.authorizeCourseSection(command.sectionId(), command.actorPersonId(), command.request());
    }
}
