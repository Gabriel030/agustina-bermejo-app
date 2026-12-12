package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.AuthorizedGradeItemsSummary;
import com.red_escuela.backend.evaluation.specialist.SectionGradeItemAuthorizer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AuthorizeGradeItemsService implements AuthorizeGradeItemsUseCase {

    private final SectionGradeItemAuthorizer authorizer;

    public AuthorizeGradeItemsService(SectionGradeItemAuthorizer authorizer) {
        this.authorizer = authorizer;
    }

    @Override
    public AuthorizedGradeItemsSummary authorizeAll(AuthorizeGradeItemsCommand command) {
        return authorizer.authorizeAll(command.actorPersonId(), command.request());
    }
}
