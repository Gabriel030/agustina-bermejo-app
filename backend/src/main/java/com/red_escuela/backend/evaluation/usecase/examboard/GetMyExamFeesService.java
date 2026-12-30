package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.MyExamFeeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardRegistrationManager;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class GetMyExamFeesService implements GetMyExamFeesUseCase {

    private final ExamBoardRegistrationManager examBoardRegistrationManager;

    public GetMyExamFeesService(ExamBoardRegistrationManager examBoardRegistrationManager) {
        this.examBoardRegistrationManager = examBoardRegistrationManager;
    }

    @Override
    public List<MyExamFeeResponse> get(Long studentId) {
        return examBoardRegistrationManager.issuedExamFees(studentId).entrySet().stream()
                .map(fee -> new MyExamFeeResponse(fee.getKey(), fee.getValue()))
                .toList();
    }
}
