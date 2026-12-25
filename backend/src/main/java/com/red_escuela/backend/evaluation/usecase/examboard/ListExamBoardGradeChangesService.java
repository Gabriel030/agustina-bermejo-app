package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardGradeChangeReader;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListExamBoardGradeChangesService implements ListExamBoardGradeChangesUseCase {

    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;
    private final ExamBoardGradeChangeReader reader;

    public ListExamBoardGradeChangesService(ExamBoardTribunalScopeResolver tribunalScopeResolver,
                                            ExamBoardGradeChangeReader reader) {
        this.tribunalScopeResolver = tribunalScopeResolver;
        this.reader = reader;
    }

    @Override
    public List<ExamBoardGradeChangeResponse> list(Long examBoardId) {
        tribunalScopeResolver.requireCurrentUserCanSee(examBoardId);
        return reader.read(examBoardId);
    }
}
