package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ExamBoardManualRegistrationReasonRequiredException extends BadRequestException {
    public ExamBoardManualRegistrationReasonRequiredException() {
        super("La inscripción manual necesita un motivo");
    }
}
