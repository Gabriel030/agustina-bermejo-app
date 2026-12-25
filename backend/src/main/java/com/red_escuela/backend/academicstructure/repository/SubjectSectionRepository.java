package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectSectionRepository extends JpaRepository<SubjectSection, Long> {

    @Query("select s from SubjectSection s where s.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE and s.shift is not null")
    List<SubjectSection> findActiveWithShift();

    @Query("select new com.red_escuela.backend.academicstructure.repository.EndedSection(s.id, s.term.endDate) from SubjectSection s where s.status = :status and s.term.endDate >= :from and s.term.endDate < :until")
    List<EndedSection> findEndedByStatus(@Param("status") StatusType status, @Param("from") java.time.LocalDateTime from, @Param("until") java.time.LocalDateTime until);


    boolean existsByCode(String code);

    List<SubjectSection> findBySubjectId(Long subjectId);

    List<SubjectSection> findBySubjectIdAndTermStatus(Long subjectId, StatusType termStatus);

    boolean existsBySubjectId(Long subjectId);

    List<SubjectSection> findByAcademicOfferingCycleId(Long cycleId);

    @Query("select new com.red_escuela.backend.academicstructure.repository.CycleSectionCount(s.academicOfferingCycle.id, count(s)) from SubjectSection s where s.academicOfferingCycle.id in :cycleIds group by s.academicOfferingCycle.id")
    List<CycleSectionCount> countByCycleIds(@Param("cycleIds") Collection<Long> cycleIds);

    List<SubjectSection> findBySubjectIdAndStatus(Long subjectId, StatusType status);

    List<SubjectSection> findByTermId(Long termId);

    boolean existsByEvaluationSchemeId(Long evaluationSchemeId);

    @Query("select s.evaluationSchemeId from SubjectSection s where s.id = :id")
    Optional<Long> findEvaluationSchemeIdById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SubjectSection s where s.id = :id")
    Optional<SubjectSection> findByIdForUpdate(@Param("id") Long id);

    @Query("select s from SubjectSection s left join fetch s.term "
            + "left join fetch s.academicOfferingCycle c left join fetch c.term where s.id = :id")
    Optional<SubjectSection> findByIdWithSchemeAndTerms(@Param("id") Long id);

    @Query("select s.subject.id as subjectId, count(s) as sectionCount from SubjectSection s where s.subject.id in :subjectIds and s.status = :status group by s.subject.id")
    List<SubjectSectionCount> countBySubjectIdsAndStatus(@Param("subjectIds") Collection<Long> subjectIds, @Param("status") StatusType status);

    interface SubjectSectionCount {
        Long getSubjectId();

        long getSectionCount();
    }

    java.util.Optional<SubjectSection> findByCode(String code);

    @Query("select new com.red_escuela.backend.academicstructure.repository.NamedId(s.code, s.id) from SubjectSection s where s.code in :codes")
    java.util.List<NamedId> findNamedIdsByCodeIn(@Param("codes") java.util.Collection<String> codes);

    @Query("select new com.red_escuela.backend.academicstructure.repository.SectionTermStart(s.id, s.term.startDate) from SubjectSection s where s.id in :ids")
    java.util.List<SectionTermStart> findTermStartsByIdIn(@Param("ids") java.util.Collection<Long> ids);
}
