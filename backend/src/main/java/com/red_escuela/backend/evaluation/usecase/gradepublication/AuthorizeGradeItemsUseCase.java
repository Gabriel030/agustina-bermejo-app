package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.AuthorizedGradeItemsSummary;

public interface AuthorizeGradeItemsUseCase {
    AuthorizedGradeItemsSummary authorizeAll(AuthorizeGradeItemsCommand command);
}
