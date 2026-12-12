package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.NewProspect;
import com.red_escuela.backend.identity.api.StudentOnboarding;
import com.red_escuela.backend.identity.api.StudentOnboardingSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class RegisterProspectTransaction {

    private final StudentOnboarding studentOnboarding;
    private final ProspectFollowUpRepository followUpRepository;
    private final Clock clock;

    public RegisterProspectTransaction(StudentOnboarding studentOnboarding, ProspectFollowUpRepository followUpRepository,
                                       Clock clock) {
        this.studentOnboarding = studentOnboarding;
        this.followUpRepository = followUpRepository;
        this.clock = clock;
    }

    @Transactional
    public Optional<StudentOnboardingSummary> registerSelfServiceIfEmailIsFree(NewProspect prospect) {
        return studentOnboarding.registerProspectIfEmailIsFree(prospect)
                .map(registered -> openFollowUp(registered, ProspectSource.WEB));
    }

    @Transactional
    public StudentOnboardingSummary registerByStaff(NewProspect prospect) {
        return openFollowUp(studentOnboarding.registerProspect(prospect), null);
    }

    private StudentOnboardingSummary openFollowUp(StudentOnboardingSummary registered, ProspectSource source) {
        followUpRepository.save(ProspectFollowUp.open(registered.studentId(), source, LocalDateTime.now(clock)));
        return registered;
    }
}
