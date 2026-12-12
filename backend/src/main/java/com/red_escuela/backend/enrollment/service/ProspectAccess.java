package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.exception.ProspectNotFoundException;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProspectAccess {

    private final StudentFinder studentFinder;
    private final ProspectFollowUpRepository followUpRepository;

    public ProspectAccess(StudentFinder studentFinder, ProspectFollowUpRepository followUpRepository) {
        this.studentFinder = studentFinder;
        this.followUpRepository = followUpRepository;
    }

    @Transactional(readOnly = true)
    public Long requirePersonId(Long studentId) {
        Student student = studentFinder.requireById(studentId);
        if (student.getOnboardingStatus() != StudentOnboardingStatus.PROSPECTO
                && !followUpRepository.existsByStudentIdAndStageIn(studentId, ProspectStage.KEPT_AFTER_CONFIRMATION)) {
            throw new ProspectNotFoundException(studentId);
        }
        return student.getPerson().getId();
    }
}
