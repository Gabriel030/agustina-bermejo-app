package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.shared.domain.Grade;
import java.math.BigDecimal;
import com.red_escuela.backend.shared.domain.Money;
import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;

public record MyExamBoardRegistrationResponse(
        Long id, Long enrollmentId, ExamBoardResponse examBoard, String status, BigDecimal score,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Money examFee) {

    public MyExamBoardRegistrationResponse withExamFee(Money fee) {
        return new MyExamBoardRegistrationResponse(id, enrollmentId, examBoard, status, score, fee);
    }

    public static MyExamBoardRegistrationResponse from(ExamBoardRegistration registration, Grade score) {
        return new MyExamBoardRegistrationResponse(
                registration.getId(),
                registration.getProgramSubjectSectionEnrollment().getId(),
                ExamBoardResponse.from(registration.getExamBoard()),
                registration.getStatus().name(),
                Grade.valueOrNull(score),
                null);
    }
}
