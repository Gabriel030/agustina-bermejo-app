package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.shared.domain.StatusType;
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
public interface CourseSubjectSectionRepository extends JpaRepository<CourseSubjectSection, Long> {

    @Query("select s from CourseSubjectSection s where s.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE and s.shift is not null")
    List<CourseSubjectSection> findActiveWithShift();

    @Query("select new com.red_escuela.backend.academicstructure.repository.EndedSection(s.id, t.endDate) from CourseSubjectSection s join s.term t left join s.academicOfferingCycle cy where s.status = :status and cy.coursePeriod.endDate is null and t.endDate >= :from and t.endDate < :until")
    List<EndedSection> findEndedByStatus(@Param("status") StatusType status, @Param("from") java.time.LocalDateTime from, @Param("until") java.time.LocalDateTime until);

    @Query("select new com.red_escuela.backend.academicstructure.repository.EndedSection(s.id, cy.coursePeriod.endDate) from CourseSubjectSection s join s.academicOfferingCycle cy where s.status = :status and cy.coursePeriod.endDate >= :from and cy.coursePeriod.endDate <= :until")
    List<EndedSection> findEndedEditionsByStatus(@Param("status") StatusType status, @Param("from") java.time.LocalDate from, @Param("until") java.time.LocalDate until);


    boolean existsByCode(String code);

    List<CourseSubjectSection> findByCourseSubjectId(Long courseSubjectId);

    List<CourseSubjectSection> findByCourseSubjectCourseId(Long courseId);

    List<CourseSubjectSection> findByAcademicOfferingCycleId(Long cycleId);

    List<CourseSubjectSection> findByAcademicOfferingCycleIdInOrderById(Collection<Long> cycleIds);

    @Query("select new com.red_escuela.backend.academicstructure.repository.CycleSectionCount(s.academicOfferingCycle.id, count(s)) from CourseSubjectSection s where s.academicOfferingCycle.id in :cycleIds group by s.academicOfferingCycle.id")
    List<CycleSectionCount> countByCycleIds(@Param("cycleIds") Collection<Long> cycleIds);

    List<CourseSubjectSection> findByCourseSubjectIdAndStatus(Long courseSubjectId, StatusType status);

    List<CourseSubjectSection> findByTermId(Long termId);

    boolean existsByEvaluationSchemeId(Long evaluationSchemeId);

    @Query("select s.evaluationSchemeId from CourseSubjectSection s where s.id = :id")
    Optional<Long> findEvaluationSchemeIdById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from CourseSubjectSection s where s.id = :id")
    Optional<CourseSubjectSection> findByIdForUpdate(@Param("id") Long id);

    @Query("select s from CourseSubjectSection s left join fetch s.term "
            + "left join fetch s.academicOfferingCycle c left join fetch c.term where s.id = :id")
    Optional<CourseSubjectSection> findByIdWithSchemeAndTerms(@Param("id") Long id);
}
