package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.dto.AuthorizeGradeItemsRequest;
import com.red_escuela.backend.evaluation.dto.AuthorizedGradeItemsSummary;
import com.red_escuela.backend.evaluation.dto.GradePublicationSlotRequest;
import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;
import com.red_escuela.backend.evaluation.entity.GradeItemSubmissionAction;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmission;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmissionAudit;
import com.red_escuela.backend.evaluation.exception.GradeItemSubmissionNotPendingException;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionAuditRepository;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SectionGradeItemAuthorizer {

    private final SectionGradeItemPublisher publisher;
    private final SectionGradeItemSubmissionRepository submissionRepository;
    private final SectionGradeItemSubmissionAuditRepository auditRepository;
    private final Clock clock;

    public SectionGradeItemAuthorizer(SectionGradeItemPublisher publisher,
                                      SectionGradeItemSubmissionRepository submissionRepository,
                                      SectionGradeItemSubmissionAuditRepository auditRepository,
                                      Clock clock) {
        this.publisher = publisher;
        this.submissionRepository = submissionRepository;
        this.auditRepository = auditRepository;
        this.clock = clock;
    }

    @Transactional
    public PublishedGradesSummary authorizeProgramSection(Long sectionId, Long personId, PublishGradeItemRequest request) {
        return authorize(SectionKind.PROGRAM, sectionId, personId, request.gradeType(), request.sequenceNumber());
    }

    @Transactional
    public PublishedGradesSummary authorizeCourseSection(Long sectionId, Long personId, PublishGradeItemRequest request) {
        return authorize(SectionKind.COURSE, sectionId, personId, request.gradeType(), request.sequenceNumber());
    }

    @Transactional
    public AuthorizedGradeItemsSummary authorizeAll(Long personId, AuthorizeGradeItemsRequest request) {
        int gradeCount = 0;
        int studentCount = 0;
        List<GradePublicationSlotRequest> slots = request.items().stream().distinct().toList();
        for (GradePublicationSlotRequest slot : slots) {
            PublishedGradesSummary summary = authorize(
                    slot.sectionKind(), slot.sectionId(), personId, slot.gradeType(), slot.sequenceNumber());
            gradeCount += summary.gradeCount();
            studentCount += summary.studentCount();
        }
        return new AuthorizedGradeItemsSummary(slots.size(), gradeCount, studentCount);
    }

@Transactional
public PublishedGradesSummary publishDirectly(
        SectionKind kind, Long sectionId, Long personId, GradeItemType type, Integer sequenceNumber) {
    submissionRepository
            .findBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(kind, sectionId, type, sequenceNumber)
            .ifPresent(submissionRepository::delete);
    auditRepository.save(SectionGradeItemSubmissionAudit.of(kind, sectionId, type, sequenceNumber,
            GradeItemSubmissionAction.PUBLISHED, personId, LocalDateTime.now(clock), null));
    return publisher.publishSlot(kind, sectionId, personId, type, sequenceNumber);
}

    private PublishedGradesSummary authorize(
            SectionKind kind, Long sectionId, Long personId, GradeItemType type, Integer sequenceNumber) {
        SectionGradeItemSubmission submission = submissionRepository
                .findBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(kind, sectionId, type, sequenceNumber)
                .filter(SectionGradeItemSubmission::isPending)
                .orElseThrow(() -> new GradeItemSubmissionNotPendingException(sectionId, type.name(), sequenceNumber));
        submissionRepository.delete(submission);
        auditRepository.save(SectionGradeItemSubmissionAudit.of(kind, sectionId, type, sequenceNumber,
                GradeItemSubmissionAction.PUBLISHED, personId, LocalDateTime.now(clock), null));
        return publisher.publishSlot(kind, sectionId, personId, type, sequenceNumber);
    }
}
