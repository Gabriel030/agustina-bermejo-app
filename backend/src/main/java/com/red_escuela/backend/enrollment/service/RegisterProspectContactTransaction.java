package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectContactResponse;
import com.red_escuela.backend.enrollment.dto.RegisterProspectContactRequest;
import com.red_escuela.backend.enrollment.entity.FollowUpContext;
import com.red_escuela.backend.enrollment.entity.PersonContactNote;
import com.red_escuela.backend.enrollment.repository.PersonContactNoteRepository;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class RegisterProspectContactTransaction {

    private final ProspectAccess prospectAccess;
    private final PersonContactNoteRepository contactRepository;
    private final CurrentPersonService currentPersonService;
    private final ProspectCrmReader crmReader;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public RegisterProspectContactTransaction(ProspectAccess prospectAccess, PersonContactNoteRepository contactRepository,
                                              CurrentPersonService currentPersonService, ProspectCrmReader crmReader,
                                              AuditTrail auditTrail, Clock clock) {
        this.prospectAccess = prospectAccess;
        this.contactRepository = contactRepository;
        this.currentPersonService = currentPersonService;
        this.crmReader = crmReader;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public ProspectContactResponse register(Long studentId, RegisterProspectContactRequest request) {
        Long personId = prospectAccess.requirePersonId(studentId);
        Long authorId = currentPersonService.resolveCurrentPerson().getId();
        PersonContactNote contact = contactRepository.saveAndFlush(PersonContactNote.register(personId,
                FollowUpContext.ADMISSION, request.type(), request.note().strip(), authorId, LocalDateTime.now(clock)));
        auditTrail.record(new AuditRecord(AuditAction.PROSPECT_CONTACT_REGISTERED, AuditEntityType.PROSPECT_CONTACT,
                contact.getId(), null, contact.auditSnapshot(), null));
        return crmReader.toContactResponse(contact);
    }
}
