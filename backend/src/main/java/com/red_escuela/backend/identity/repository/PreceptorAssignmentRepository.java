package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PreceptorAssignmentRepository extends JpaRepository<PreceptorAssignment, Long> {

    List<PreceptorAssignment> findByPersonId(Long personId);

    List<PreceptorAssignment> findByProgramCohortId(Long programCohortId);

    List<PreceptorAssignment> findBySubjectSectionIdIn(Collection<Long> subjectSectionIds);

    List<PreceptorAssignment> findByCourseId(Long courseId);

    List<PreceptorAssignment> findByProgramCohortIdIn(Collection<Long> programCohortIds);

    List<PreceptorAssignment> findByCourseIdIn(Collection<Long> courseIds);

    List<PreceptorAssignment> findBySubjectSectionIdOrderByIdAsc(Long subjectSectionId);

    List<PreceptorAssignment> findByCourseSectionIdOrderByIdAsc(Long courseSectionId);

    List<PreceptorAssignment> findByCourseSectionIdIn(Collection<Long> courseSectionIds);

    int countByPersonId(Long personId);

    boolean existsByPersonIdAndSubjectSectionId(Long personId, Long subjectSectionId);

    boolean existsByPersonIdAndCourseSectionId(Long personId, Long courseSectionId);

    boolean existsByPersonIdAndCourseId(Long personId, Long courseId);

    boolean existsByPersonIdAndProgramCohortId(Long personId, Long programCohortId);

    String ACTIVE_PERSON_IDS = "select p.id from Person p where p.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE";

    @Query("select a from PreceptorAssignment a where a.personId = :personId and a.personId not in (" + ACTIVE_PERSON_IDS + ") order by a.id")
    List<PreceptorAssignment> findOrphanedByPersonId(@Param("personId") Long personId);

    @Query("select a from PreceptorAssignment a where a.personId not in (" + ACTIVE_PERSON_IDS + ") order by a.id")
    List<PreceptorAssignment> findAllOrphaned();

    @Query("select distinct a.subjectSectionId from PreceptorAssignment a where a.subjectSectionId in :ids and a.personId in (" + ACTIVE_PERSON_IDS + ")")
    List<Long> findSubjectSectionIdsWithActivePreceptor(@Param("ids") Collection<Long> ids);

    @Query("select distinct a.courseSectionId from PreceptorAssignment a where a.courseSectionId in :ids and a.personId in (" + ACTIVE_PERSON_IDS + ")")
    List<Long> findCourseSectionIdsWithActivePreceptor(@Param("ids") Collection<Long> ids);

    @Query("select distinct a.programCohortId from PreceptorAssignment a where a.programCohortId in :ids and a.personId in (" + ACTIVE_PERSON_IDS + ")")
    List<Long> findProgramCohortIdsWithActivePreceptor(@Param("ids") Collection<Long> ids);

    @Query("select distinct a.courseId from PreceptorAssignment a where a.courseId in :ids and a.personId in (" + ACTIVE_PERSON_IDS + ")")
    List<Long> findCourseIdsWithActivePreceptor(@Param("ids") Collection<Long> ids);
}
