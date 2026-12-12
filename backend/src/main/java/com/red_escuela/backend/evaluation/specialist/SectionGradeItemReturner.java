package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.dto.ReturnGradeItemRequest;
import com.red_escuela.backend.evaluation.entity.GradeItemSubmissionAction;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmission;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmissionAudit;
import com.red_escuela.backend.evaluation.events.GradesReturnedEvent;
import com.red_escuela.backend.evaluation.exception.GradeItemSubmissionNotPendingException;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionAuditRepository;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class SectionGradeItemReturner {

    private final SectionFinder sectionFinder;
    private final SectionGradeItemPublisher publisher;
    private final SectionGradeItemSubmissionRepository submissionRepository;
    private final SectionGradeItemSubmissionAuditRepository auditRepository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;

    public SectionGradeItemReturner(SectionFinder sectionFinder,
                                    SectionGradeItemPublisher publisher,
                                    SectionGradeItemSubmissionRepository submissionRepository,
                                    SectionGradeItemSubmissionAuditRepository auditRepository,
                                    Clock clock,
                                    ApplicationEventPublisher eventPublisher) {
        this.sectionFinder = sectionFinder;
        this.publisher = publisher;
        this.submissionRepository = submissionRepository;
        this.auditRepository = auditRepository;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void returnProgramSection(Long sectionId, Long personId, ReturnGradeItemRequest request) {
        returnToDraft(SectionKind.PROGRAM, sectionId, personId, request.gradeType(), request.sequenceNumber(), request.reason());
    }

    @Transactional
    public void returnCourseSection(Long sectionId, Long personId, ReturnGradeItemRequest request) {
        returnToDraft(SectionKind.COURSE, sectionId, personId, request.gradeType(), request.sequenceNumber(), request.reason());
    }

    private void returnToDraft(
            SectionKind kind, Long sectionId, Long personId, GradeItemType type, Integer sequenceNumber, String reason) {
        sectionFinder.requireExists(kind, sectionId);
        SectionGradeItemSubmission submission = submissionRepository
                .findBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(kind, sectionId, type, sequenceNumber)
                .filter(SectionGradeItemSubmission::isPending)
                .orElseThrow(() -> new GradeItemSubmissionNotPendingException(sectionId, type.name(), sequenceNumber));
        LocalDateTime now = LocalDateTime.now(clock);
        Long teacherPersonId = submission.getSubmittedById();
        submission.returnToDraft(now, personId, reason);
        auditRepository.save(SectionGradeItemSubmissionAudit.of(
                kind, sectionId, type, sequenceNumber, GradeItemSubmissionAction.RETURNED, personId, now, reason));
        eventPublisher.publishEvent(GradesReturnedEvent.returnedFor(
                sectionId, publisher.sectionNameOf(kind, sectionId), type.displayName(), sequenceNumber, reason, teacherPersonId));
    }
}
