package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemPublication;
import com.red_escuela.backend.evaluation.exception.GradeItemPendingAuthorizationLockedException;
import com.red_escuela.backend.evaluation.exception.GradeItemPublishedLockedException;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemPublicationRepository;
import com.red_escuela.backend.evaluation.repository.SectionGradeItemSubmissionRepository;
import org.springframework.stereotype.Component;

@Component
public class GradeItemPublicationLockChecker {

    private final SectionGradeItemPublicationRepository publicationRepository;
    private final SectionGradeItemSubmissionRepository submissionRepository;

    public GradeItemPublicationLockChecker(SectionGradeItemPublicationRepository publicationRepository,
                                           SectionGradeItemSubmissionRepository submissionRepository) {
        this.publicationRepository = publicationRepository;
        this.submissionRepository = submissionRepository;
    }

    public void requireUnlocked(SectionKind kind, Long sectionId, GradeItemType type, Integer sequenceNumber) {
        if (type == GradeItemType.FINAL) {
            return;
        }
        int sequence = SectionGradeItemPublication.sequenceKey(sequenceNumber);
        if (publicationRepository.existsBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(
                kind, sectionId, type, sequence)) {
            throw new GradeItemPublishedLockedException(type.name(), sequenceNumber);
        }
        if (submissionRepository.findBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(
                kind, sectionId, type, sequence).filter(submission -> submission.isPending()).isPresent()) {
            throw new GradeItemPendingAuthorizationLockedException(type.name(), sequenceNumber);
        }
    }
}
