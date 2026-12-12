package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.repository.PersonContactNoteRepository;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class SyncProspectStageTransaction {

    private final StudentFinder studentFinder;
    private final ProspectFollowUpRepository followUpRepository;
    private final PersonContactNoteRepository contactRepository;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public SyncProspectStageTransaction(StudentFinder studentFinder, ProspectFollowUpRepository followUpRepository,
                                        PersonContactNoteRepository contactRepository, AuditTrail auditTrail, Clock clock) {
        this.studentFinder = studentFinder;
        this.followUpRepository = followUpRepository;
        this.contactRepository = contactRepository;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void applicationApproved(Long personId, String programName) {
        findFollowUp(personId)
                .filter(followUp -> !followUp.isIn(ProspectStage.ENROLLED))
                .ifPresent(followUp -> moveAndNote(followUp, personId, ProspectStage.ENROLLED,
                        "Solicitud de ingreso a " + programName + " aprobada: el interesado quedó inscripto"));
    }

    @Transactional
    public void applicationRejected(Long personId, String programName, String reason) {
        findFollowUp(personId)
                .filter(followUp -> followUp.isIn(ProspectStage.APPLICATION_SUBMITTED))
                .ifPresent(followUp -> moveAndNote(followUp, personId, ProspectStage.CONTACTED,
                        rejectionNote(programName, reason)));
    }

    @Transactional
    public void applicationExpired(Long personId, String programName, int days) {
        findFollowUp(personId)
                .filter(followUp -> followUp.isIn(ProspectStage.APPLICATION_SUBMITTED))
                .ifPresent(followUp -> moveAndNote(followUp, personId, ProspectStage.CONTACTED,
                        "La solicitud de ingreso a " + programName + " venció a los " + days
                                + " días sin resolverse: el interesado volvió a Contactado"));
    }

    private Optional<ProspectFollowUp> findFollowUp(Long personId) {
        return studentFinder.findIdByPersonId(personId).flatMap(followUpRepository::findById);
    }

    private void moveAndNote(ProspectFollowUp followUp, Long personId, ProspectStage target, String note) {
        LocalDateTime now = LocalDateTime.now(clock);
        String before = followUp.auditSnapshot();
        followUp.moveTo(target, now);
        followUpRepository.saveAndFlush(followUp);
        contactRepository.save(PersonContactNote.registerBySystem(personId, FollowUpContext.ADMISSION, note, now));
        auditTrail.record(new AuditRecord(AuditAction.PROSPECT_FOLLOW_UP_CHANGED, AuditEntityType.PROSPECT_FOLLOW_UP,
                followUp.getStudentId(), before, followUp.auditSnapshot(), null));
    }

    private static String rejectionNote(String programName, String reason) {
        String note = "Solicitud de ingreso a " + programName + " rechazada: el interesado volvió a Contactado";
        return reason == null || reason.isBlank() ? note : note + ". Motivo: " + reason.strip();
    }
}
