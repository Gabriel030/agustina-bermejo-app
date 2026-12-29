package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProgramEnrollmentRepository extends JpaRepository<ProgramEnrollment, Long> {
    boolean existsByIdAndProgramCohortIdIn(Long id, Collection<Long> programCohortIds);

    interface TransitionSourceRow {
        Long getEnrollmentId();

        Long getStudentId();

        Long getProgramId();

        ProgramEnrollmentStatus getStatus();

        java.time.LocalDate getCursadaStart();

        Integer getEntryYear();

        java.time.LocalDate getExpectedGraduationOn();
    }

    interface TransitionEnrollmentRow {
        Long getEnrollmentId();

        String getLastname();

        String getName();

        Long getCohortId();

        String getCohortCode();

        java.time.LocalDate getCursadaStart();

        Integer getEntryYear();
    }

    @Query("""
            select e.id as enrollmentId, e.student.id as studentId, e.program.id as programId, e.status as status,
                   c.cursadaStart as cursadaStart, e.entryYear as entryYear,
                   e.expectedGraduationOn as expectedGraduationOn
            from ProgramEnrollment e left join e.programCohort c
            where e.plan.id = :planId and e.status in :statuses
            order by e.id
            """)
    List<TransitionSourceRow> findTransitionSources(@Param("planId") Long planId,
                                                    @Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    @Query("""
            select e.id as enrollmentId, e.student.id as studentId, e.program.id as programId, e.status as status,
                   c.cursadaStart as cursadaStart, e.entryYear as entryYear,
                   e.expectedGraduationOn as expectedGraduationOn
            from ProgramEnrollment e left join e.programCohort c
            where e.plan.id = :planId and e.status in :statuses and e.id = :enrollmentId
            """)
    java.util.Optional<TransitionSourceRow> findTransitionSource(@Param("planId") Long planId,
            @Param("statuses") Collection<ProgramEnrollmentStatus> statuses, @Param("enrollmentId") Long enrollmentId);

    @Query("""
            select e.id as enrollmentId, p.lastname as lastname, p.name as name, c.id as cohortId, c.code as cohortCode,
                   c.cursadaStart as cursadaStart, e.entryYear as entryYear
            from ProgramEnrollment e join e.student s join s.person p left join e.programCohort c
            where e.id in :ids
            """)
    List<TransitionEnrollmentRow> findTransitionEnrollmentRows(@Param("ids") Collection<Long> ids);

    interface GraduationImpactCandidateRow {
        Long getEnrollmentId();

        String getLastname();

        String getName();
    }

    @Query("""
            select e.id as enrollmentId, p.lastname as lastname, p.name as name
            from ProgramEnrollment e join e.student s join s.person p
            where e.status in :statuses
              and e.plan.id in (select ps.plan.id from ProgramSubject ps
                                where ps.subject.id = :subjectId
                                  and (ps.status is null or ps.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE))
            order by p.lastname, p.name, e.id
            """)
    List<GraduationImpactCandidateRow> findGraduationImpactCandidates(@Param("subjectId") Long subjectId,
                                                                    @Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    boolean existsByStudentIdAndProgramIdAndIdNot(Long studentId, Long programId, Long id);

    interface PlanIdOfEnrollment {
        Long getEnrollmentId();

        Long getPlanId();
    }

    interface GraduationCandidateRow {
        Long getEnrollmentId();

        Long getStudentId();

        String getLastname();

        String getName();

        DocumentType getDocumentType();

        String getDocumentNumber();

        String getTitleName();
    }

    @Query("""
            select e.id as enrollmentId, e.student.id as studentId, p.lastname as lastname, p.name as name,
                   p.documentType as documentType, p.dni as documentNumber, e.program.name as titleName
            from ProgramEnrollment e join e.student s join s.person p
            where e.status = com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus.COMPLETED
              and e.completionDate is not null
              and (:pattern is null or lower(p.lastname) like :pattern or lower(p.name) like :pattern
                   or lower(concat(p.lastname, ' ', p.name)) like :pattern or lower(concat(p.name, ' ', p.lastname)) like :pattern
                   or p.dni like :pattern)
            order by p.lastname, p.name, e.id
            """)
    List<GraduationCandidateRow> findGraduationCandidates(@Param("pattern") String pattern);

    interface StatusMatrixStudentRow {
        Long getEnrollmentId();

        Long getStudentId();

        String getLastname();

        String getName();

        String getDocumentNumber();

        ProgramEnrollmentStatus getStatus();

        Long getCohortId();

        String getCohortCode();

        Integer getEntryYear();
    }

    @Query("""
            select e.id as enrollmentId, e.student.id as studentId, p.lastname as lastname, p.name as name,
                   p.dni as documentNumber, e.status as status, c.id as cohortId, c.code as cohortCode,
                   e.entryYear as entryYear
            from ProgramEnrollment e join e.student s join s.person p left join e.programCohort c
            where e.plan.id = :planId and e.status in :statuses
            order by p.lastname, p.name, e.id
            """)
    List<StatusMatrixStudentRow> findStatusMatrixStudents(@Param("planId") Long planId,
            @Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    @Query("select e.id as enrollmentId, e.plan.id as planId from ProgramEnrollment e where e.id in :ids")
    List<PlanIdOfEnrollment> findPlanIdsByIdIn(@Param("ids") Collection<Long> ids);

    @Modifying(flushAutomatically = true)
    @Query("delete from ProgramEnrollment e where e.id in :ids")
    int deleteByIdIn(@Param("ids") Collection<Long> ids);

    boolean existsByProgramIdAndStatusIn(Long programId, Collection<ProgramEnrollmentStatus> statuses);

    boolean existsByProgramCohortId(Long programCohortId);

    long countByProgramIdAndStatusIn(Long programId, Collection<ProgramEnrollmentStatus> statuses);

    @Query("select e from ProgramEnrollment e left join fetch e.programCohort where e.plan.id = :planId and e.status in :statuses order by e.id")
    List<ProgramEnrollment> findByPlanIdAndStatusInWithCohort(@Param("planId") Long planId,
            @Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    boolean existsByPlanIdAndStatusIn(Long planId, Collection<ProgramEnrollmentStatus> statuses);

    long countByPlanIdAndStatusIn(Long planId, Collection<ProgramEnrollmentStatus> statuses);

    @Query("select e.id from ProgramEnrollment e where e.plan.id = :planId and e.status in :statuses")
    List<Long> findIdsByPlanIdAndStatusIn(@Param("planId") Long planId,
            @Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    @Query("""
            select e.programCohort.id as targetId, count(distinct e.student.id) as total
            from ProgramEnrollment e
            where e.programCohort.id in :cohortIds and e.status = :status
            group by e.programCohort.id
            """)
    List<TargetStudentCount> countStudentsByCohortIds(@Param("cohortIds") Collection<Long> cohortIds,
                                                      @Param("status") ProgramEnrollmentStatus status);

    boolean existsByStudentIdAndStatusIn(Long studentId, Collection<ProgramEnrollmentStatus> statuses);

    @EntityGraph(attributePaths = {"program", "programCohort"})
    List<ProgramEnrollment> findByStudentId(Long studentId);

    @Query("""
            select e.student.id, c.code from ProgramEnrollment e join e.programCohort c
            where e.student.id in :studentIds and e.status <> :excluded
            order by e.enrollmentDate, e.id
            """)
    List<Object[]> findCohortCodesByStudentIds(@Param("studentIds") Collection<Long> studentIds,
                                               @Param("excluded") ProgramEnrollmentStatus excluded);

    @Query("""
            select distinct e.student.id from ProgramEnrollment e join e.programCohort c
            where c.code = :code and e.status <> :excluded
            """)
    List<Long> findStudentIdsByCohortCode(@Param("code") String code, @Param("excluded") ProgramEnrollmentStatus excluded);

    @Query("select distinct e.student.id from ProgramEnrollment e where e.programCohort is null and e.status <> :excluded")
    List<Long> findStudentIdsWithoutCohort(@Param("excluded") ProgramEnrollmentStatus excluded);

    @Query("""
            select distinct c.code from ProgramEnrollment e join e.programCohort c
            where e.status <> :excluded order by c.code
            """)
    List<String> findCohortCodesInUse(@Param("excluded") ProgramEnrollmentStatus excluded);

    @Query("""
            select e.student.id, p.name from ProgramEnrollment e join e.program p
            where e.student.id in :studentIds and e.status <> :excluded
            order by e.enrollmentDate, e.id
            """)
    List<Object[]> findProgramNamesByStudentIds(@Param("studentIds") Collection<Long> studentIds,
                                                @Param("excluded") ProgramEnrollmentStatus excluded);

    @Query("""
            select distinct e.student.id from ProgramEnrollment e join e.program p
            where p.name = :name and e.status <> :excluded
            """)
    List<Long> findStudentIdsByProgramName(@Param("name") String name, @Param("excluded") ProgramEnrollmentStatus excluded);

    @Query("select distinct e.student.id from ProgramEnrollment e where e.status in :statuses")
    List<Long> findStudentIdsByStatusIn(@Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    @Query("select distinct e.student.id from ProgramEnrollment e where e.program.id = :programId and e.status in :statuses")
    List<Long> findStudentIdsByProgramIdAndStatusIn(@Param("programId") Long programId,
                                                    @Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    @Query("""
            select distinct p.name from ProgramEnrollment e join e.program p
            where e.status <> :excluded order by p.name
            """)
    List<String> findProgramNamesInUse(@Param("excluded") ProgramEnrollmentStatus excluded);

    @EntityGraph(attributePaths = {"student", "student.person", "program"})
    @Query("select e from ProgramEnrollment e where e.id in :ids")
    List<ProgramEnrollment> findAllWithStudentAndProgramByIdIn(@Param("ids") Collection<Long> ids);

    @Query("select e.id from ProgramEnrollment e where e.id in :ids and e.program.teachingMode = com.red_escuela.backend.academicstructure.entity.TeachingMode.ONLINE")
    List<Long> findIdsOfOnlineOnlyEnrollments(@Param("ids") Collection<Long> ids);

    List<ProgramEnrollment> findByStudentIdAndProgramIdAndStatusIn(
            Long studentId, Long programId, List<ProgramEnrollmentStatus> statuses);

    @Query("select e.id from ProgramEnrollment e where e.student.id = :studentId and e.program.id = :programId order by e.id")
    List<Long> findIdsByStudentIdAndProgramId(@Param("studentId") Long studentId, @Param("programId") Long programId);

    @Query("select e.id from ProgramEnrollment e where e.admissionApplication.id = :applicationId")
    java.util.Optional<Long> findIdByAdmissionApplicationId(@Param("applicationId") Long applicationId);

    List<ProgramEnrollment> findByStatus(ProgramEnrollmentStatus status);

    List<ProgramEnrollment> findByStatusInAndIdGreaterThanOrderByIdAsc(List<ProgramEnrollmentStatus> statuses, Long lastId, Pageable pageable);

    @Query("select e.id from ProgramEnrollment e where e.program.id = :programId and e.status in :statuses order by e.id")
    List<Long> findIdsByProgramIdAndStatusIn(@Param("programId") Long programId, @Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    @Query("select distinct e.student.id from ProgramEnrollment e where e.status in :statuses")
    List<Long> findDistinctStudentIdsByStatusIn(@Param("statuses") Collection<ProgramEnrollmentStatus> statuses);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from ProgramEnrollment e where e.id = :id")
    java.util.Optional<ProgramEnrollment> findByIdForUpdate(@Param("id") Long id);

    boolean existsByIdAndStatus(Long id, ProgramEnrollmentStatus status);

    interface BillingTemplateRef {
        Long getProgramId();

        Long getTemplateId();
    }

    @Query("""
            select e.program.id as programId, coalesce(e.currentBillingTemplateId, cohort.templateId) as templateId
            from ProgramEnrollment e
            left join e.programCohort cohort
            where e.id = :id
            """)
    java.util.Optional<BillingTemplateRef> findBillingTemplateRef(@Param("id") Long id);

    @Query("select e.id as enrollmentId, e.program.id as targetId from ProgramEnrollment e where e.id in :ids")
    List<EnrollmentReminderTargetRow> findReminderTargetRows(@Param("ids") Collection<Long> ids);

    @Query("select e.id as enrollmentId, e.program.name as name from ProgramEnrollment e where e.id in :ids")
    List<EnrollmentNameRow> findNameRows(@Param("ids") Collection<Long> ids);

    @Query("select new com.red_escuela.backend.enrollment.repository.ProgramEnrollmentDateRow(e.id, e.student.id, e.program.id, e.enrollmentDate) from ProgramEnrollment e where e.student.id in :studentIds and e.program.id in :programIds order by e.id")
    List<ProgramEnrollmentDateRow> findDateRowsByStudentIdInAndProgramIdIn(@Param("studentIds") Collection<Long> studentIds, @Param("programIds") Collection<Long> programIds);

    java.util.Optional<ProgramEnrollment> findFirstByStudentIdAndProgramIdOrderByIdAsc(Long studentId, Long programId);

    @Query("select distinct e.student.person.id from ProgramEnrollment e where e.program.id = :programId and e.status = :status and e.student.person.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE")
    java.util.List<Long> findStudentPersonIdsByProgramAndStatus(Long programId, ProgramEnrollmentStatus status);

    @Query("select distinct e.student.person.id from ProgramEnrollment e where e.status = :status and e.student.person.status = com.red_escuela.backend.shared.domain.StatusType.ACTIVE")
    java.util.List<Long> findStudentPersonIdsByStatus(ProgramEnrollmentStatus status);

    @Query("select e.id from ProgramEnrollment e where e.student.id = :studentId")
    List<Long> findIdsByStudentId(@Param("studentId") Long studentId);

    @Query("select e.student.person.id from ProgramEnrollment e where e.id = :id")
    Optional<Long> findStudentPersonIdById(@Param("id") Long id);

    @Query("select e.student.id as studentId, e.program.name as name, cast(e.status as string) as status from ProgramEnrollment e where e.student.id in :studentIds order by e.id")
    List<StudentEnrollmentRow> findSummaryRowsByStudentIds(@Param("studentIds") Collection<Long> studentIds);

    @Query("""
            select e.id as enrollmentId, s.id as studentId, p.dni as studentDni, o.id as offeringId, o.name as offeringName
            from ProgramEnrollment e join e.student s join s.person p join e.program o
            where e.id in :ids
            """)
    List<EnrollmentHeaderRow> findHeaderRowsByIdIn(@Param("ids") Collection<Long> ids);

    @Query("""
            select e.id as enrollmentId, s.id as studentId, p.dni as studentDni, o.id as offeringId, o.name as offeringName
            from ProgramEnrollment e join e.student s join s.person p join e.program o
            where s.id = :studentId
            order by e.id
            """)
    List<EnrollmentHeaderRow> findHeaderRowsByStudentId(@Param("studentId") Long studentId);
}
