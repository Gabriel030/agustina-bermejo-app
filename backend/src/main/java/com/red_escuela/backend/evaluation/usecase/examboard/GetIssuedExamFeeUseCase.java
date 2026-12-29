package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.shared.domain.Money;

public interface GetIssuedExamFeeUseCase {

    Money get(Long registrationId);
}
