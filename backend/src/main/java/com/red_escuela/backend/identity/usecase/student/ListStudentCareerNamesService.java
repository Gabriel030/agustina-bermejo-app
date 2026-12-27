package com.red_escuela.backend.identity.usecase.student;

import com.red_escuela.backend.identity.specialist.StudentCareerNameReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListStudentCareerNamesService implements ListStudentCareerNamesUseCase {

    private final StudentCareerNameReader studentCareerNameReader;

    public ListStudentCareerNamesService(StudentCareerNameReader studentCareerNameReader) {
        this.studentCareerNameReader = studentCareerNameReader;
    }

    @Override
    public List<String> list() {
        return studentCareerNameReader.readAll();
    }
}
