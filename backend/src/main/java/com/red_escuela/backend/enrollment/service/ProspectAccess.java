package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.exception.ProspectNotFoundException;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProspectAccess {

    private final StudentFinder studentFinder;

    public ProspectAccess(StudentFinder studentFinder) {
        this.studentFinder = studentFinder;
    }

    @Transactional(readOnly = true)
    public Long requirePersonId(Long studentId) {
        Student student = studentFinder.requireById(studentId);
        if (student.getOnboardingStatus() != StudentOnboardingStatus.PROSPECTO) {
            throw new ProspectNotFoundException(studentId);
        }
        return student.getPerson().getId();
    }
}
