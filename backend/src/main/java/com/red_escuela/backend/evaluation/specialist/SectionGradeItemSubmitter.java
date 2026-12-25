package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.api.SectionTeachingFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.GradePublicationCircuit;
import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;
import com.red_escuela.backend.evaluation.entity.GradeItemSubmissionAction;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmission;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmissionAudit;
import com.red_escuela.backend.evaluation.events.GradesSubmittedForAuthorizationEvent;
import com.red_escuela.backend.evaluation.exception.GradeItemAlreadySubmittedException;
import com.red_escuela.backend.evaluation.exception.GradeItemTypeNotPublishableException;
import com.red_escuela.backend.evaluation.exception.GradePublicationCircuitIsDirectException;
import com.red_escuela.backend.evaluation.exception.NoPendingGradesToPublishException;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemPublicationRepository;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionAuditRepository;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class SectionGradeItemSubmitter {

    private final SectionFinder sectionFinder;
    private final SectionTeachingFinder sectionTeachingFinder;
    private final SectionGradeItemPublisher publisher;
    private final SectionGradeItemPublicationRepository publicationRepository;
    private final SectionGradeItemSubmissionRepository submissionRepository;
    private final SectionGradeItemSubmissionAuditRepository auditRepository;
    private final Clock clock;
    private final ApplicationEventPublisher eventPublisher;
    private final GradePublicationAuthorityChecker authorityChecker;
    private final SectionGradeItemAuthorizer authorizer;

    public SectionGradeItemSubmitter(SectionFinder sectionFinder,
                                     SectionTeachingFinder sectionTeachingFinder,
                                     SectionGradeItemPublisher publisher,
                                     SectionGradeItemPublicationRepository publicationRepository,
                                     SectionGradeItemSubmissionRepository submissionRepository,
                                     SectionGradeItemSubmissionAuditRepository auditRepository,
                                     Clock clock,
                                     ApplicationEventPublisher eventPublisher,
                                     GradePublicationAuthorityChecker authorityChecker,
                                     SectionGradeItemAuthorizer authorizer) {
        this.sectionFinder = sectionFinder;
        this.sectionTeachingFinder = sectionTeachingFinder;
        this.publisher = publisher;
        this.publicationRepository = publicationRepository;
        this.submissionRepository = submissionRepository;
        this.auditRepository = auditRepository;
        this.clock = clock;
        this.eventPublisher = eventPublisher;
        this.authorityChecker = authorityChecker;
        this.authorizer = authorizer;
    }

    @Transactional
    public PublishedGradesSummary submitProgramSection(
            Long sectionId, Long instructorId, Long personId, PublishGradeItemRequest request) {
        return submit(SectionKind.PROGRAM, sectionId, instructorId, personId, request.gradeType(), request.sequenceNumber());
    }

    @Transactional
    public PublishedGradesSummary submitCourseSection(
            Long sectionId, Long instructorId, Long personId, PublishGradeItemRequest request) {
        return submit(SectionKind.COURSE, sectionId, instructorId, personId, request.gradeType(), request.sequenceNumber());
    }

    private PublishedGradesSummary submit(
            SectionKind kind, Long sectionId, Long instructorId, Long personId, GradeItemType type, Integer sequenceNumber) {
        if (type == GradeItemType.FINAL) {
            throw new GradeItemTypeNotPublishableException(type.name());
        }
        sectionFinder.requireExists(kind, sectionId);
        sectionTeachingFinder.requireTeaches(kind, sectionId, instructorId);
        if (sectionFinder.gradePublicationCircuitOf(kind, sectionId) != GradePublicationCircuit.SECRETARIAT_AUTHORIZATION) {
            throw new GradePublicationCircuitIsDirectException(sectionId);
        }
        if (authorityChecker.currentActorCanAuthorize()) {
            return authorizer.publishDirectly(kind, sectionId, personId, type, sequenceNumber);
        }
        if (publicationRepository.existsBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(
                kind, sectionId, type, sequenceNumber)) {
            throw new NoPendingGradesToPublishException(sectionId, type.name(), sequenceNumber);
        }
        int gradeCount = (int) publisher.countGrades(kind, sectionId, type, sequenceNumber);
        if (gradeCount == 0) {
            throw new NoPendingGradesToPublishException(sectionId, type.name(), sequenceNumber);
        }
        LocalDateTime now = LocalDateTime.now(clock);
        SectionGradeItemSubmission existing = submissionRepository
                .findBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(kind, sectionId, type, sequenceNumber)
                .orElse(null);
        if (existing == null) {
            submissionRepository.save(SectionGradeItemSubmission.pending(kind, sectionId, type, sequenceNumber, now, personId));
        } else if (existing.isPending()) {
            throw new GradeItemAlreadySubmittedException(type.name(), sequenceNumber);
        } else {
            existing.resubmit(now, personId);
        }
        auditRepository.save(SectionGradeItemSubmissionAudit.of(
                kind, sectionId, type, sequenceNumber, GradeItemSubmissionAction.SUBMITTED, personId, now, null));
        eventPublisher.publishEvent(GradesSubmittedForAuthorizationEvent.submittedFor(
                sectionId, publisher.sectionNameOf(kind, sectionId), type.displayName(), sequenceNumber));
        return new PublishedGradesSummary(gradeCount, (int) publisher.countEnrollments(kind, sectionId, type, sequenceNumber));
    }
}
