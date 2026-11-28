package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardManager;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetExamBoardService implements GetExamBoardUseCase {

    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;
    private final ExamBoardManager examBoardManager;

    public GetExamBoardService(ExamBoardTribunalScopeResolver tribunalScopeResolver, ExamBoardManager examBoardManager) {
        this.tribunalScopeResolver = tribunalScopeResolver;
        this.examBoardManager = examBoardManager;
    }

    @Override
    public ExamBoardResponse get(Long examBoardId) {
        tribunalScopeResolver.requireCurrentUserCanSee(examBoardId);
        return ExamBoardResponse.from(examBoardManager.get(examBoardId));
    }
}
