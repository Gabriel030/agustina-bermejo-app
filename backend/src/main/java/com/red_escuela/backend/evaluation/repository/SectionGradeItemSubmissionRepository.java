package com.red_escuela.backend.evaluation.repository;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SectionGradeItemSubmissionRepository extends JpaRepository<SectionGradeItemSubmission, Long> {

    Optional<SectionGradeItemSubmission> findBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(
            SectionKind sectionKind, Long sectionId, GradeItemType gradeItemType, int sequenceNumber);
}
