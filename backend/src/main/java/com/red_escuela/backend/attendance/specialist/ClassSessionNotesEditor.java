package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;
import com.red_escuela.backend.attendance.dto.ClassSessionResponse;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.entity.ClassSessionRevision;
import com.red_escuela.backend.attendance.entity.ClassSessionStatus;
import com.red_escuela.backend.attendance.exception.ClassSessionCanceledException;
import com.red_escuela.backend.attendance.exception.ClassSessionNotFoundException;
import com.red_escuela.backend.attendance.policy.ClassSessionNotesPolicy;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import com.red_escuela.backend.attendance.repository.ClassSessionRevisionRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Objects;

@Service
public class ClassSessionNotesEditor {

    private final ClassSessionRepository classSessionRepository;
    private final ClassSessionRevisionRepository revisionRepository;
    private final AttendanceSectionAccessChecker sectionAccess;
    private final ClassSessionNotesPolicy notesPolicy = new ClassSessionNotesPolicy();

    public ClassSessionNotesEditor(ClassSessionRepository classSessionRepository,
                                   ClassSessionRevisionRepository revisionRepository,
                                   AttendanceSectionAccessChecker sectionAccess) {
        this.classSessionRepository = classSessionRepository;
        this.revisionRepository = revisionRepository;
        this.sectionAccess = sectionAccess;
    }

    @Transactional
    public ClassSessionResponse edit(ClassBookSectionKind kind, Long sectionId, Long instructorId, LocalDate classDate,
                                     String topic, String observations, String reason) {
        String newTopic = normalized(topic);
        String newObservations = normalized(observations);
        notesPolicy.requireWithinLimits(newTopic, newObservations);
        ClassSession session = find(kind, sectionId, classDate);
        if (session.getStatus() == ClassSessionStatus.CANCELED) {
            throw new ClassSessionCanceledException(classDate);
        }
        String resultingTopic = topic == null ? session.getTopic() : newTopic;
        String resultingObservations = observations == null ? session.getObservations() : newObservations;
        boolean changed = !Objects.equals(session.getTopic(), resultingTopic)
                || !Objects.equals(session.getObservations(), resultingObservations);
        if (changed) {
            String correctionReason = correctionReasonFor(session, reason);
            ClassSessionRevision revision = new ClassSessionRevision();
            revision.setClassSession(session);
            revision.setEditedBy(sectionAccess.resolveInstructor(instructorId));
            revision.setPreviousTopic(session.getTopic());
            revision.setPreviousObservations(session.getObservations());
            revision.setNewTopic(resultingTopic);
            revision.setNewObservations(resultingObservations);
            revision.setEditedAt(ApplicationTime.now());
            revision.setReason(correctionReason);
            revisionRepository.save(revision);
            session.setTopic(resultingTopic);
            session.setObservations(resultingObservations);
            classSessionRepository.save(session);
        }
        return ClassSessionResponse.from(session);
    }

    private ClassSession find(ClassBookSectionKind kind, Long sectionId, LocalDate classDate) {
        return (switch (kind) {
            case PROGRAM -> classSessionRepository.findBySubjectSectionIdAndClassDate(sectionId, classDate);
            case COURSE -> classSessionRepository.findByCourseSubjectSectionIdAndClassDate(sectionId, classDate);
        }).orElseThrow(() -> new ClassSessionNotFoundException(sectionId, classDate));
    }

    private String correctionReasonFor(ClassSession session, String reason) {
        if (session.getTopic() == null) {
            return null;
        }
        return notesPolicy.requireCorrectionReason(reason);
    }

    private String normalized(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
