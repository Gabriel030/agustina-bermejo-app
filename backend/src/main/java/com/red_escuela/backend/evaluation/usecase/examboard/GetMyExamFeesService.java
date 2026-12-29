package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.MyExamFeeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardRegistrationManager;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.Money;

import java.util.List;

@UseCase
public class GetMyExamFeesService implements GetMyExamFeesUseCase {

    private final ExamBoardRegistrationManager examBoardRegistrationManager;

    public GetMyExamFeesService(ExamBoardRegistrationManager examBoardRegistrationManager) {
        this.examBoardRegistrationManager = examBoardRegistrationManager;
    }

    @Override
    public List<MyExamFeeResponse> get(Long studentId) {
        return examBoardRegistrationManager.listByStudent(studentId).stream()
                .<MyExamFeeResponse>mapMulti((registration, fees) -> {
                    Money amount = examBoardRegistrationManager.issuedExamFee(registration.getId());
                    if (amount != null) {
                        fees.accept(new MyExamFeeResponse(registration.getId(), amount));
                    }
                })
                .toList();
    }
}
