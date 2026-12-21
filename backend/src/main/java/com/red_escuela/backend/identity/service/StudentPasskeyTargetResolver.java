package com.red_escuela.backend.identity.service;

import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.exception.StudentNotFoundException;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.specialist.PasskeySettings;
import com.red_escuela.backend.identity.specialist.StudentOnlyTargetPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StudentPasskeyTargetResolver {
    private final PasskeySettings passkeySettings;
    private final StudentRepository studentRepository;
    private final StudentOnlyTargetPolicy studentOnlyTargetPolicy;

    public StudentPasskeyTargetResolver(PasskeySettings passkeySettings, StudentRepository studentRepository,
                                        StudentOnlyTargetPolicy studentOnlyTargetPolicy) {
        this.passkeySettings = passkeySettings;
        this.studentRepository = studentRepository;
        this.studentOnlyTargetPolicy = studentOnlyTargetPolicy;
    }

    @Transactional(readOnly = true)
    public Long resolveManageablePersonId(Long studentId) {
        passkeySettings.requireEnabled();
        Student student = studentRepository.findById(studentId).orElseThrow(() -> new StudentNotFoundException(studentId));
        studentOnlyTargetPolicy.requireStudentOnly(studentId);
        return student.getPerson().getId();
    }
}
