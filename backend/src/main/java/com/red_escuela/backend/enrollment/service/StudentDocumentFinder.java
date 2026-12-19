package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.StudentDocument;
import com.red_escuela.backend.enrollment.repository.StudentDocumentRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StudentDocumentFinder {

    private final StudentDocumentRepository studentDocumentRepository;

    public StudentDocumentFinder(StudentDocumentRepository studentDocumentRepository) {
        this.studentDocumentRepository = studentDocumentRepository;
    }

    public List<StudentDocument> findByStudentId(Long studentId) {
        return studentDocumentRepository.findByStudentId(studentId);
    }
}
