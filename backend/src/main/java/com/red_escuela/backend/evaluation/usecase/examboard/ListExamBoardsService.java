package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardListFilter;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListExamBoardsService implements ListExamBoardsUseCase {

    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;

    public ListExamBoardsService(ExamBoardTribunalScopeResolver tribunalScopeResolver) {
        this.tribunalScopeResolver = tribunalScopeResolver;
    }

    @Override
    public List<ExamBoardResponse> list(ExamBoardListFilter filter) {
        return tribunalScopeResolver.listVisibleToCurrentUser(filter.status()).stream().map(ExamBoardResponse::from).toList();
    }
}
