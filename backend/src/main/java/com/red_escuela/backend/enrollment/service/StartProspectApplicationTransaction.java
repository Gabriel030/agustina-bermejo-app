package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectApplicationResponse;
import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class StartProspectApplicationTransaction {

    private final ProspectAccess prospectAccess;
    private final StudentFinder studentFinder;
    private final ProgramEnrollmentApplicationRepository applicationRepository;
    private final ProgramApplicationRegistrar applicationRegistrar;
    private final ProspectFollowUpRepository followUpRepository;
    private final PersonNameFinder personNameFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public StartProspectApplicationTransaction(ProspectAccess prospectAccess, StudentFinder studentFinder,
                                               ProgramEnrollmentApplicationRepository applicationRepository,
                                               ProgramApplicationRegistrar applicationRegistrar,
                                               ProspectFollowUpRepository followUpRepository,
                                               PersonNameFinder personNameFinder, AuditTrail auditTrail, Clock clock) {
        this.prospectAccess = prospectAccess;
        this.studentFinder = studentFinder;
        this.applicationRepository = applicationRepository;
        this.applicationRegistrar = applicationRegistrar;
        this.followUpRepository = followUpRepository;
        this.personNameFinder = personNameFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public ProspectApplicationResponse start(Long studentId, Long programId, Long cohortId) {
        prospectAccess.requirePersonId(studentId);
        Optional<ProgramEnrollmentApplication> existing = applicationRepository
                .findByStudentIdAndProgramIdAndStatus(studentId, programId, ProgramEnrollmentApplicationStatus.PENDING);
        boolean alreadyExisted = existing.isPresent();
        ProgramEnrollmentApplication application = existing
                .orElseGet(() -> applicationRegistrar.register(studentFinder.requireById(studentId), programId, cohortId));
        LocalDateTime now = LocalDateTime.now(clock);
        ProspectFollowUp followUp = followUpRepository.findById(studentId)
                .orElseGet(() -> followUpRepository.saveAndFlush(ProspectFollowUp.open(studentId, null, now)));
        if (!followUp.isIn(ProspectStage.APPLICATION_SUBMITTED)) {
            String before = followUp.auditSnapshot();
            followUp.moveTo(ProspectStage.APPLICATION_SUBMITTED, now);
            followUpRepository.saveAndFlush(followUp);
            auditTrail.record(new AuditRecord(AuditAction.PROSPECT_APPLICATION_STARTED, AuditEntityType.PROSPECT_FOLLOW_UP,
                    studentId, before, followUp.auditSnapshot() + ",applicationId=" + application.getId(), null));
        }
        return new ProspectApplicationResponse(application.getId(), application.getProgram().getId(),
                application.getProgram().getName(), application.getProgramCohort().getId(), application.getStatus(),
                alreadyExisted, ProspectFollowUpResponse.from(followUp, assigneeName(followUp.getAssignedPersonId()))
                .withInterest(application.getProgram().getId(), application.getProgramCohort().getId()));
    }

    private String assigneeName(Long personId) {
        if (personId == null) {
            return null;
        }
        Map<Long, String> names = personNameFinder.findFullNamesByPersonId(List.of(personId));
        return names.get(personId);
    }
}
