package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface CurriculumPlanRepository extends JpaRepository<CurriculumPlan, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select cp from CurriculumPlan cp where cp.id = :id")
    Optional<CurriculumPlan> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("select cp from CurriculumPlan cp where cp.id = :id")
    Optional<CurriculumPlan> findByIdForShare(@Param("id") Long id);

    @Query("""
            select cp from CurriculumPlan cp
            where cp.program.id = :programId
            and cp.status = com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus.ACTIVE
            """)
    Optional<CurriculumPlan> findActiveByProgramId(@Param("programId") Long programId);

    List<CurriculumPlan> findByProgramIdOrderByVersionNumberAsc(Long programId);

    List<CurriculumPlan> findByResolutionIdOrderByProgramIdAscVersionNumberAsc(Long resolutionId);

    List<CurriculumPlan> findByResolutionIdInOrderByProgramIdAscVersionNumberAsc(java.util.Collection<Long> resolutionIds);

    @Query("""
            select coalesce(max(cp.versionNumber), 0) from CurriculumPlan cp where cp.program.id = :programId
            """)
    int findLastVersionNumber(@Param("programId") Long programId);

    @Query("""
            select cp from CurriculumPlan cp
            where cp.program.id = :programId
            and cp.status <> com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus.DRAFT
            order by cp.versionNumber desc
            """)
    List<CurriculumPlan> findPublishedByProgramId(@Param("programId") Long programId);

    @Query("""
            select cp from CurriculumPlan cp
            where cp.status in (com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus.ACTIVE,
                                com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus.EXPIRED)
            and cp.validFrom <= :today
            and (cp.validUntil is null or cp.validUntil >= :today)
            order by cp.versionNumber desc
            """)
    List<CurriculumPlan> findOpenCandidatesOn(@Param("today") LocalDate today);

    @Query("""
            select cp from CurriculumPlan cp
            where cp.program.id = :programId
            and cp.status <> com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus.DRAFT
            and cp.versionNumber > :versionNumber
            and cp.validFrom <= :termEnd
            order by cp.versionNumber
            """)
    List<CurriculumPlan> findPublishedAfterVersionStartingBy(@Param("programId") Long programId,
                                                             @Param("versionNumber") int versionNumber,
                                                             @Param("termEnd") LocalDate termEnd);

    default Optional<CurriculumPlan> findCurrentByProgramId(Long programId, LocalDate today) {
        List<CurriculumPlan> published = findPublishedByProgramId(programId);
        return published.stream().filter(plan -> plan.isOpenForNewStudents(today)).findFirst()
                .or(() -> published.stream().filter(plan -> !plan.getValidFrom().isAfter(today)).findFirst())
                .or(() -> published.stream().findFirst());
    }
}
