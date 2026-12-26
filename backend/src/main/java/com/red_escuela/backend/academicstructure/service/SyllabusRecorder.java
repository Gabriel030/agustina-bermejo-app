package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.SyllabusContent;
import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;
import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;
import com.red_escuela.backend.academicstructure.entity.Syllabus;
import com.red_escuela.backend.academicstructure.entity.SyllabusVersion;
import com.red_escuela.backend.academicstructure.exception.SyllabusDraftNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SyllabusKindMismatchException;
import com.red_escuela.backend.academicstructure.exception.SyllabusNotAssociatedException;
import com.red_escuela.backend.academicstructure.exception.SyllabusNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SyllabusOwnProgramCannotBeReplacedException;
import com.red_escuela.backend.academicstructure.exception.SyllabusReadOnlyAssociatedException;
import com.red_escuela.backend.academicstructure.exception.SyllabusSelfAssociationException;
import com.red_escuela.backend.academicstructure.exception.SyllabusSourceWithoutProgramException;
import com.red_escuela.backend.academicstructure.exception.SyllabusWithoutPublishedVersionException;
import com.red_escuela.backend.academicstructure.repository.SyllabusRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SyllabusRecorder {

    private final SyllabusRepository syllabusRepository;
    private final SyllabusHolderDirectory holderDirectory;
    private final SyllabusReader syllabusReader;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public SyllabusRecorder(SyllabusRepository syllabusRepository, SyllabusHolderDirectory holderDirectory,
                            SyllabusReader syllabusReader, AuditTrail auditTrail, Clock clock) {
        this.syllabusRepository = syllabusRepository;
        this.holderDirectory = holderDirectory;
        this.syllabusReader = syllabusReader;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public SyllabusVersionResponse saveDraft(SyllabusOwnerReference reference, SyllabusContent content) {
        SyllabusHolderDirectory.Holder holder = holderDirectory.resolve(reference);
        Long actorId = actorId();
        LocalDateTime now = LocalDateTime.now(clock);
        Syllabus syllabus = holder.syllabusId() == null
                ? startOwnSyllabus(reference, actorId, now)
                : loadOwned(reference, holder.syllabusId());
        SyllabusVersion draft = syllabus.saveDraft(content, actorId, now);
        syllabusRepository.saveAndFlush(syllabus);
        auditTrail.record(new AuditRecord(AuditAction.SYLLABUS_DRAFT_SAVED, AuditEntityType.SYLLABUS, syllabus.getId(), null,
                describe(draft), null));
        return SyllabusVersionResponse.from(draft);
    }

    @Transactional
    public SyllabusVersionResponse startDraftFromCurrent(SyllabusOwnerReference reference) {
        Syllabus syllabus = loadOwned(reference, requireSyllabusId(reference));
        SyllabusVersion draft = syllabus.startDraftFromCurrent(actorId(), LocalDateTime.now(clock));
        syllabusRepository.saveAndFlush(syllabus);
        auditTrail.record(new AuditRecord(AuditAction.SYLLABUS_DRAFT_SAVED, AuditEntityType.SYLLABUS, syllabus.getId(), null,
                describe(draft), null));
        return SyllabusVersionResponse.from(draft);
    }

    @Transactional
    public SyllabusVersionResponse publish(SyllabusOwnerReference reference) {
        Syllabus syllabus = loadOwned(reference, requireSyllabusId(reference));
        String before = syllabus.draft().map(this::describe).orElse(null);
        SyllabusVersion published = syllabus.publishDraft(actorId(), LocalDateTime.now(clock));
        syllabusRepository.saveAndFlush(syllabus);
        auditTrail.record(new AuditRecord(AuditAction.SYLLABUS_PUBLISHED, AuditEntityType.SYLLABUS, syllabus.getId(), before,
                describe(published), null));
        return SyllabusVersionResponse.from(published);
    }

    @Transactional
    public void discardDraft(SyllabusOwnerReference reference) {
        Syllabus syllabus = loadOwned(reference, requireSyllabusId(reference));
        syllabus.discardDraft().orElseThrow(() -> new SyllabusDraftNotFoundException(syllabus.getId()));
        if (syllabus.hasNoVersions() && holderDirectory.countPointingTo(reference.kind(), syllabus.getId()) == 1) {
            holderDirectory.pointTo(reference, null);
            syllabusRepository.flush();
            syllabusRepository.delete(syllabus);
            syllabusRepository.flush();
        } else {
            syllabusRepository.saveAndFlush(syllabus);
        }
    }

    @Transactional
    public SyllabusViewResponse associate(SyllabusOwnerReference reference, Long sourceId) {
        if (reference.id().equals(sourceId)) {
            throw new SyllabusSelfAssociationException(reference);
        }
        SyllabusHolderDirectory.Holder holder = holderDirectory.resolve(reference);
        SyllabusOwnerReference sourceReference = SyllabusOwnerReference.of(reference.kind(), sourceId);
        SyllabusHolderDirectory.Holder source = holderDirectory.resolve(sourceReference);
        if (source.syllabusId() == null) {
            throw new SyllabusSourceWithoutProgramException(sourceReference);
        }
        Syllabus syllabus = syllabusRepository.findById(source.syllabusId()).orElseThrow();
        if (syllabus.getOriginKind() != reference.kind()) {
            throw new SyllabusKindMismatchException(reference, syllabus.getId());
        }
        if (syllabus.isOwnedBy(reference.kind(), reference.id())) {
            throw new SyllabusSelfAssociationException(reference);
        }
        requireNoOwnProgram(reference, holder);
        holderDirectory.pointTo(reference, syllabus);
        auditTrail.record(new AuditRecord(AuditAction.SYLLABUS_ASSOCIATED, AuditEntityType.SYLLABUS, syllabus.getId(),
                holder.syllabusId() == null ? null : String.valueOf(holder.syllabusId()),
                reference.kind() + ":" + reference.id(), null));
        return syllabusReader.viewOf(syllabus, reference);
    }

    @Transactional
    public SyllabusViewResponse dissociate(SyllabusOwnerReference reference, boolean copyCurrent) {
        SyllabusHolderDirectory.Holder holder = holderDirectory.resolve(reference);
        if (holder.syllabusId() == null) {
            throw new SyllabusNotAssociatedException(reference);
        }
        Syllabus shared = syllabusRepository.findById(holder.syllabusId()).orElseThrow();
        if (shared.isOwnedBy(reference.kind(), reference.id())) {
            throw new SyllabusNotAssociatedException(reference);
        }
        Long actorId = actorId();
        LocalDateTime now = LocalDateTime.now(clock);
        SyllabusViewResponse view = SyllabusViewResponse.withoutSyllabus();
        if (copyCurrent) {
            SyllabusVersion current = shared.currentVersion()
                    .orElseThrow(() -> new SyllabusWithoutPublishedVersionException(shared.getId()));
            Syllabus own = syllabusRepository.saveAndFlush(
                    Syllabus.startFromCurrentOf(reference.kind(), reference.id(), current, actorId, now));
            holderDirectory.pointTo(reference, own);
            view = syllabusReader.viewOf(own, reference);
        } else {
            holderDirectory.pointTo(reference, null);
        }
        auditTrail.record(new AuditRecord(AuditAction.SYLLABUS_DISSOCIATED, AuditEntityType.SYLLABUS, shared.getId(),
                reference.kind() + ":" + reference.id(), null, copyCurrent ? "copyCurrent" : null));
        return view;
    }

    private Syllabus startOwnSyllabus(SyllabusOwnerReference reference, Long actorId, LocalDateTime now) {
        Syllabus syllabus = syllabusRepository.saveAndFlush(
                Syllabus.startFor(reference.kind(), reference.id(), actorId, now));
        holderDirectory.pointTo(reference, syllabus);
        return syllabus;
    }

    private Long requireSyllabusId(SyllabusOwnerReference reference) {
        Long syllabusId = holderDirectory.resolve(reference).syllabusId();
        if (syllabusId == null) {
            throw new SyllabusNotFoundException(reference);
        }
        return syllabusId;
    }

    private Syllabus loadOwned(SyllabusOwnerReference reference, Long syllabusId) {
        Syllabus syllabus = syllabusRepository.findById(syllabusId).orElseThrow();
        if (!syllabus.isOwnedBy(reference.kind(), reference.id())) {
            throw new SyllabusReadOnlyAssociatedException(reference, syllabusId);
        }
        return syllabus;
    }

    private void requireNoOwnProgram(SyllabusOwnerReference reference, SyllabusHolderDirectory.Holder holder) {
        if (holder.syllabusId() == null) {
            return;
        }
        Syllabus current = syllabusRepository.findById(holder.syllabusId()).orElseThrow();
        if (current.isOwnedBy(reference.kind(), reference.id())) {
            throw new SyllabusOwnProgramCannotBeReplacedException(reference);
        }
    }

    private String describe(SyllabusVersion version) {
        return "v" + version.getVersionNumber() + " " + version.getStatus();
    }

    private static Long actorId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return null;
        }
        try {
            return Long.valueOf(authentication.getName());
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
