package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamRightQuoteResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationEligibilityResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardRegistrationManager;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.module.DebtBlockDecision;

@UseCase
public class GetExamBoardRegistrationEligibilityService implements GetExamBoardRegistrationEligibilityUseCase {

    private final ExamBoardRegistrationManager examBoardRegistrationManager;

    public GetExamBoardRegistrationEligibilityService(ExamBoardRegistrationManager examBoardRegistrationManager) {
        this.examBoardRegistrationManager = examBoardRegistrationManager;
    }

    @Override
    public ExamBoardRegistrationEligibilityResponse get(GetExamBoardRegistrationEligibilityCommand command) {
        DebtBlockDecision decision = examBoardRegistrationManager.decideDebtBlockOfStudent(
                command.studentId(), command.examBoardId(), command.programSectionEnrollmentId());
        return ExamBoardRegistrationEligibilityResponse.from(decision).withExamRight(ExamRightQuoteResponse.from(
                examBoardRegistrationManager.quoteExamRight(command.studentId(), command.programSectionEnrollmentId())));
    }
}
