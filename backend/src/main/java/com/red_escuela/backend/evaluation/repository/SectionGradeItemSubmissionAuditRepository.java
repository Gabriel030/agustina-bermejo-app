package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmissionAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SectionGradeItemSubmissionAuditRepository extends JpaRepository<SectionGradeItemSubmissionAudit, Long> {

    List<SectionGradeItemSubmissionAudit> findBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumberOrderByOccurredAtAscIdAsc(
            SectionKind sectionKind, Long sectionId, GradeItemType gradeItemType, int sequenceNumber);
}
