package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.shared.export.ExportedFile;

public interface ExportStudentsUseCase {
    ExportedFile exportStudents(ExportStudentsCommand command);
}
