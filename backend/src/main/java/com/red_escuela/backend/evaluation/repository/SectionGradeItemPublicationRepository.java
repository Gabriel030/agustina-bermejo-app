package com.red_escuela.backend.evaluation.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemPublication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SectionGradeItemPublicationRepository extends JpaRepository<SectionGradeItemPublication, Long> {

    @Query("select distinct new com.red_escuela.backend.evaluation.repository.PublishedSectionRef(p.sectionKind, p.sectionId) from SectionGradeItemPublication p")
    List<PublishedSectionRef> findDistinctPublishedSections();

    List<SectionGradeItemPublication> findBySectionKindAndSectionId(SectionKind sectionKind, Long sectionId);

    boolean existsBySectionKindAndSectionIdAndGradeItemTypeAndSequenceNumber(
            SectionKind sectionKind, Long sectionId, GradeItemType gradeItemType, int sequenceNumber);

    @Modifying
    @Query("""
            delete from SectionGradeItemPublication p
            where p.sectionKind = com.red_escuela.backend.academicstructure.domain.SectionKind.PROGRAM
              and p.sectionId = :sectionId and p.gradeItemType = :type and p.sequenceNumber = :sequenceNumber
              and not exists (select 1 from GradeItem g
                              where g.programSubjectSectionEnrollment.subjectSection.id = :sectionId
                                and g.type = :type and g.sequenceNumber = :sequenceNumber)
            """)
    int deleteWithoutGradeItems(@Param("sectionId") Long sectionId,
                                @Param("type") com.red_escuela.backend.evaluation.entity.GradeItemType type,
                                @Param("sequenceNumber") int sequenceNumber);
}
