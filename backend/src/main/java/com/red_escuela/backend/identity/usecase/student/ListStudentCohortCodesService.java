package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.specialist.StudentCohortCodeReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListStudentCohortCodesService implements ListStudentCohortCodesUseCase {

    private final StudentCohortCodeReader studentCohortCodeReader;

    public ListStudentCohortCodesService(StudentCohortCodeReader studentCohortCodeReader) {
        this.studentCohortCodeReader = studentCohortCodeReader;
    }

    @Override
    public List<String> list() {
        return studentCohortCodeReader.readAll();
    }
}
