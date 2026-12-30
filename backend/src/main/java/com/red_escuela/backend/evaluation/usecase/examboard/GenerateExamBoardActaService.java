package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardActaFile;
import com.red_escuela.backend.evaluation.specialist.ExamBoardActaExporter;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalScopeResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GenerateExamBoardActaService implements GenerateExamBoardActaUseCase {

    private final ExamBoardActaExporter exporter;
    private final ExamBoardTribunalScopeResolver tribunalScopeResolver;

    public GenerateExamBoardActaService(ExamBoardActaExporter exporter, ExamBoardTribunalScopeResolver tribunalScopeResolver) {
        this.exporter = exporter;
        this.tribunalScopeResolver = tribunalScopeResolver;
    }

    @Override
    public ExamBoardActaFile generate(GenerateExamBoardActaCommand command) {
        Long requiredTribunalInstructorId = tribunalScopeResolver.restrictedInstructorIdOfCurrentUser(command.examBoardId()).orElse(null);
        return exporter.export(command.examBoardId(), requiredTribunalInstructorId, command.format());
    }
}
