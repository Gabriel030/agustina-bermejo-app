package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardListFilter;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@UseCase
public class ListExamBoardsService implements ListExamBoardsUseCase {

    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;
    private final ExamBoardRegistrationRepository registrationRepository;

    public ListExamBoardsService(ExamBoardTribunalScopeResolver tribunalScopeResolver, ExamBoardRegistrationRepository registrationRepository) {
        this.tribunalScopeResolver = tribunalScopeResolver;
        this.registrationRepository = registrationRepository;
    }

    @Override
    public List<ExamBoardResponse> list(ExamBoardListFilter filter) {
        List<ExamBoardResponse> boards = tribunalScopeResolver.listVisibleToCurrentUser(filter.status()).stream().map(ExamBoardResponse::from).toList();
        Map<Long, Integer> counts = registeredCounts(boards.stream().map(ExamBoardResponse::id).toList());
        return boards.stream().map(board -> board.withRegisteredCount(counts.getOrDefault(board.id(), 0))).toList();
    }

    Map<Long, Integer> registeredCounts(List<Long> examBoardIds) {
        Map<Long, Integer> counts = new HashMap<>();
        if (examBoardIds.isEmpty()) {
            return counts;
        }
        for (Object[] row : registrationRepository.countActiveByExamBoardIds(examBoardIds)) {
            counts.put((Long) row[0], ((Long) row[1]).intValue());
        }
        return counts;
    }
}
