package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.dto.StudentDocumentResponse;
import com.red_escuela.backend.enrollment.service.StudentDocumentFinder;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListStudentDocumentsService implements ListStudentDocumentsUseCase {

    private final StudentDocumentFinder studentDocumentFinder;

    public ListStudentDocumentsService(StudentDocumentFinder studentDocumentFinder) {
        this.studentDocumentFinder = studentDocumentFinder;
    }

    @Override
    public List<StudentDocumentResponse> list(Long studentId) {
        return studentDocumentFinder.findByStudentId(studentId).stream()
                .map(StudentDocumentResponse::from).toList();
    }
}
