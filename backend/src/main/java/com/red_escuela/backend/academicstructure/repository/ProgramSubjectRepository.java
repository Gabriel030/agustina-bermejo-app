package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProgramSubjectRepository extends JpaRepository<ProgramSubject, Long> {

    @EntityGraph(attributePaths = "subject")
    @Query("""
            select ps from ProgramSubject ps
            where ps.plan.id = :planId
            and (ps.status is null or ps.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE)
            order by ps.id
            """)
    List<ProgramSubject> findActiveByPlanId(@Param("planId") Long planId);

    @EntityGraph(attributePaths = "subject")
    List<ProgramSubject> findByPlanIdOrderById(Long planId);

    int countByPlanId(Long planId);

    @Query("""
            select count(ps) from ProgramSubject ps
            where ps.plan.status = com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus.ACTIVE
            and (ps.status is null or ps.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE)
            """)
    long countActiveInActivePlans();

    @Query("""
            select ps.plan.id as planId, count(ps) as subjectCount from ProgramSubject ps
            where ps.plan.id in :planIds
            group by ps.plan.id
            """)
    List<PlanSubjectCount> countByPlanIds(@Param("planIds") Collection<Long> planIds);

    @Query("""
            select distinct ps.subject.id as subjectId, ps.program.name as programName from ProgramSubject ps
            where ps.subject.id in :subjectIds
            """)
    List<SubjectProgramName> findProgramNamesBySubjectIds(@Param("subjectIds") Collection<Long> subjectIds);

    interface SubjectProgramName {
        Long getSubjectId();

        String getProgramName();
    }

    interface PlanSubjectCount {
        Long getPlanId();

        long getSubjectCount();
    }

    List<ProgramSubject> findByPlanIdAndStatusOrderById(Long planId, StatusType status);

    Optional<ProgramSubject> findByPlanIdAndSubjectId(Long planId, Long subjectId);

    @Query("""
            select count(ps) > 0 from ProgramSubject ps
            where ps.plan.id = :planId and ps.subject.id = :subjectId
            and (ps.status is null or ps.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE)
            """)
    boolean existsActiveByPlanIdAndSubjectId(@Param("planId") Long planId, @Param("subjectId") Long subjectId);

    List<ProgramSubject> findByProgramIdAndElectiveGroupId(Long programId, Long electiveGroupId);
}
