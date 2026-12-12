package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.dto.ClassBookPageResponse;

public interface ListClassBookUseCase {
    ClassBookPageResponse listClassBook(ListClassBookCommand command);
}
