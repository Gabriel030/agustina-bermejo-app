package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.dto.ClassSessionResponse;

public interface UpdateClassSessionNotesUseCase {
    ClassSessionResponse updateClassSessionNotes(UpdateClassSessionNotesCommand command);
}
