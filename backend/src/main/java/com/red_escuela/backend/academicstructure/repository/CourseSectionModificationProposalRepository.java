package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.CourseSectionModificationProposal;
import com.red_escuela.backend.academicstructure.entity.SectionModificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CourseSectionModificationProposalRepository extends JpaRepository<CourseSectionModificationProposal, Long> {

    Optional<CourseSectionModificationProposal> findFirstByCourseSectionIdAndStatus(Long courseSectionId, SectionModificationStatus status);

    @Query("""
            select p from CourseSectionModificationProposal p
            where p.courseSection.id in :sectionIds
              and p.id = (select max(q.id) from CourseSectionModificationProposal q where q.courseSection.id = p.courseSection.id)
            """)
    List<CourseSectionModificationProposal> findLatestByCourseSectionIds(@Param("sectionIds") Collection<Long> sectionIds);

    @Query("""
            select distinct p.courseSection.name from CourseSectionModificationProposal p
            join p.slots s
            where p.status = com.red_escuela.backend.academicstructure.entity.SectionModificationStatus.PENDING
            and s.classroom.id = :classroomId
            """)
    List<String> findSectionNamesWithPendingProposalIn(@Param("classroomId") Long classroomId);

    @Query("""
            select distinct p from CourseSectionModificationProposal p
            join fetch p.courseSection cs
            join fetch cs.courseSubject
            join fetch cs.academicOfferingCycle c
            left join fetch c.program
            left join fetch c.course
            left join fetch p.requestedBy
            left join fetch p.slots ps
            left join fetch ps.classroom
            where p.status = com.red_escuela.backend.academicstructure.entity.SectionModificationStatus.PENDING
              and c.status = com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus.APPROVED
            order by p.requestedAt asc, p.id asc
            """)
    List<CourseSectionModificationProposal> findPendingOfApprovedCyclesOrderByRequestedAt();
}
