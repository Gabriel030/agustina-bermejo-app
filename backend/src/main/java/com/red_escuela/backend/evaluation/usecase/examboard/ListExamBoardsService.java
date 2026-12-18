package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardListFilter;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.specialist.ExamBoardRegisteredCounter;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;
import java.util.Map;

@UseCase
public class ListExamBoardsService implements ListExamBoardsUseCase {

    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;

    private final ExamBoardRegisteredCounter registeredCounter;

    public ListExamBoardsService(ExamBoardTribunalScopeResolver tribunalScopeResolver, ExamBoardRegisteredCounter registeredCounter) {
        this.tribunalScopeResolver = tribunalScopeResolver;
        this.registeredCounter = registeredCounter;
    }

    @Override
    public List<ExamBoardResponse> list(ExamBoardListFilter filter) {
        List<ExamBoard> boards = tribunalScopeResolver.listVisibleToCurrentUser(filter.status());
        Map<Long, Integer> counts = registeredCounter.countByExamBoardIds(boards.stream().map(ExamBoard::getId).toList());
        return boards.stream().map(board -> ExamBoardResponse.from(board).withRegisteredCount(counts.getOrDefault(board.getId(), 0))).toList();
    }
}
