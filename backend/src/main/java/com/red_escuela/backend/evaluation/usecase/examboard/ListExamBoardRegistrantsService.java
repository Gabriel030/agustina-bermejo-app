package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardManager;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListExamBoardRegistrantsService implements ListExamBoardRegistrantsUseCase {

    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;
    private final ExamBoardManager examBoardManager;

    public ListExamBoardRegistrantsService(ExamBoardTribunalScopeResolver tribunalScopeResolver, ExamBoardManager examBoardManager) {
        this.tribunalScopeResolver = tribunalScopeResolver;
        this.examBoardManager = examBoardManager;
    }

    @Override
    public List<ExamBoardRegistrationSummaryResponse> list(Long examBoardId) {
        tribunalScopeResolver.requireCurrentUserCanSee(examBoardId);
        return examBoardManager.listRegistrantsWithDetail(examBoardId);
    }
}
