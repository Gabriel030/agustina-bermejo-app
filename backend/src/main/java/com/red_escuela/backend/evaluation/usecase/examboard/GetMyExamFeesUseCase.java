package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.MyExamFeeResponse;

import java.util.List;

public interface GetMyExamFeesUseCase {

    List<MyExamFeeResponse> get(Long studentId);
}
