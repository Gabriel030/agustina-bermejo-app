package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.dto.StudentDocumentResponse;

import java.util.List;

public interface ListStudentDocumentsUseCase {
    List<StudentDocumentResponse> list(Long studentId);
}
