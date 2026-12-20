package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.api.TemporaryCredentialsIssuer;
import com.red_escuela.backend.identity.exception.StudentNotFoundException;
import com.red_escuela.backend.identity.repository.StudentRepository;
import org.springframework.stereotype.Service;

@Service
public class TemporaryCredentialsReissuer {
    private final TemporaryCredentialsIssuer temporaryCredentialsIssuer;
    private final StudentRepository studentRepository;

    public TemporaryCredentialsReissuer(TemporaryCredentialsIssuer temporaryCredentialsIssuer,
                                        StudentRepository studentRepository) {
        this.temporaryCredentialsIssuer = temporaryCredentialsIssuer;
        this.studentRepository = studentRepository;
    }

    public void reissue(Long personId) {
        temporaryCredentialsIssuer.issueTemporaryCredentials(personId);
    }

    public void reissueForStudent(Long studentId) {
        Long personId = studentRepository.findById(studentId)
                .orElseThrow(() -> new StudentNotFoundException(studentId))
                .getPerson().getId();
        temporaryCredentialsIssuer.issueTemporaryCredentials(personId);
    }
}
