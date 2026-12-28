package com.red_escuela.backend.evaluation.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class ExamBoardGradeChangeNotFoundException extends NotFoundException {
    public ExamBoardGradeChangeNotFoundException(Long changeId) {
        super("No existe el cambio de nota " + changeId + " en esta mesa");
    }
}
