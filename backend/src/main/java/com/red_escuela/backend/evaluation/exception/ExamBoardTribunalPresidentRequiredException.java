package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.BadRequestException;

public class ExamBoardTribunalPresidentRequiredException extends BadRequestException {
    public ExamBoardTribunalPresidentRequiredException() {
        super("El tribunal de la mesa necesita un presidente");
    }
}
