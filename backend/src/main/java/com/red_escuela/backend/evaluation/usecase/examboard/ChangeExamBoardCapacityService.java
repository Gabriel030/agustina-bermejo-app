package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardCapacityKeeper;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeExamBoardCapacityService implements ChangeExamBoardCapacityUseCase {

    private final ExamBoardCapacityKeeper capacityKeeper;

    public ChangeExamBoardCapacityService(ExamBoardCapacityKeeper capacityKeeper) {
        this.capacityKeeper = capacityKeeper;
    }

    @Override
    public ExamBoardResponse change(ChangeExamBoardCapacityCommand command) {
        return capacityKeeper.change(command.examBoardId(), command.capacity());
    }
}
