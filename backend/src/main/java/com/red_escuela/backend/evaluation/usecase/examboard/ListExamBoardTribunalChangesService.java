package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalChangeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalHistoryReader;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListExamBoardTribunalChangesService implements ListExamBoardTribunalChangesUseCase {

    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;
    private final ExamBoardTribunalHistoryReader historyReader;

    public ListExamBoardTribunalChangesService(ExamBoardTribunalScopeResolver tribunalScopeResolver,
                                               ExamBoardTribunalHistoryReader historyReader) {
        this.tribunalScopeResolver = tribunalScopeResolver;
        this.historyReader = historyReader;
    }

    @Override
    public List<ExamBoardTribunalChangeResponse> list(Long examBoardId) {
        tribunalScopeResolver.requireCurrentUserCanSee(examBoardId);
        return historyReader.read(examBoardId);
    }
}
