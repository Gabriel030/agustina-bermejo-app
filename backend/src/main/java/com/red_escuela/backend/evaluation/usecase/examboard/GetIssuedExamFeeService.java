package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.specialist.ExamBoardRegistrationManager;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.Money;

@UseCase
public class GetIssuedExamFeeService implements GetIssuedExamFeeUseCase {

    private final ExamBoardRegistrationManager examBoardRegistrationManager;

    public GetIssuedExamFeeService(ExamBoardRegistrationManager examBoardRegistrationManager) {
        this.examBoardRegistrationManager = examBoardRegistrationManager;
    }

    @Override
    public Money get(Long registrationId) {
        return examBoardRegistrationManager.issuedExamFee(registrationId);
    }
}
