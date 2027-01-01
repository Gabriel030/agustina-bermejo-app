package com.red_escuela.backend.enrollment.repository;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProgramEnrollmentApplicationRepository extends JpaRepository<ProgramEnrollmentApplication, Long> {

    List<ProgramEnrollmentApplication> findByStudentIdOrderByRequestedAtDesc(Long studentId);

    @Query("select a.student.id as studentId, a.program.id as programId, c.id as programCohortId from ProgramEnrollmentApplication a "
            + "left join a.programCohort c where a.student.id in :studentIds order by a.requestedAt desc, a.id desc")
    List<ProspectInterestRow> findInterestRowsNewestFirst(@Param("studentIds") Collection<Long> studentIds);

    @EntityGraph(attributePaths = {"student.person", "program", "programCohort", "decidedBy"})
    List<ProgramEnrollmentApplication> findByStatusOrderByRequestedAtAsc(ProgramEnrollmentApplicationStatus status);

    @EntityGraph(attributePaths = {"student.person", "program", "programCohort", "decidedBy"})
    @Query(value = """
            select a from ProgramEnrollmentApplication a
            where a.status in :statuses
              and (lower(concat(coalesce(a.student.person.name, ''), ' ', coalesce(a.student.person.lastname, ''))) like :pattern escape '!'
                   or coalesce(a.student.person.dni, '') like :dniPattern escape '!')
            order by a.decidedAt desc, a.id desc
            """,
            countQuery = """
            select count(a) from ProgramEnrollmentApplication a
            where a.status in :statuses
              and (lower(concat(coalesce(a.student.person.name, ''), ' ', coalesce(a.student.person.lastname, ''))) like :pattern escape '!'
                   or coalesce(a.student.person.dni, '') like :dniPattern escape '!')
            """)
    Page<ProgramEnrollmentApplication> searchByStatuses(@Param("statuses") Collection<ProgramEnrollmentApplicationStatus> statuses,
                                                        @Param("pattern") String pattern,
                                                        @Param("dniPattern") String dniPattern, Pageable pageable);

    @Query("""
            select a.id as applicationId, concat(str(c.intake), ' ', str(extract(year from c.cursadaStart))) as name
            from ProgramEnrollmentApplication a join a.programCohort c
            where a.id in :ids
            """)
    List<ApplicationCohortName> findCohortNamesByApplicationIds(@Param("ids") Collection<Long> ids);

    Optional<ProgramEnrollmentApplication> findByStudentIdAndProgramIdAndStatus(
            Long studentId, Long programId, ProgramEnrollmentApplicationStatus status);

    Optional<ProgramEnrollmentApplication> findByAdmissionInvoiceIdAndStatus(Long admissionInvoiceId, ProgramEnrollmentApplicationStatus status);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ProgramEnrollmentApplication a where a.admissionInvoiceId = :invoiceId and a.status = :status")
    Optional<ProgramEnrollmentApplication> findLockedByAdmissionInvoiceIdAndStatus(@Param("invoiceId") Long admissionInvoiceId,
                                                                                 @Param("status") ProgramEnrollmentApplicationStatus status);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ProgramEnrollmentApplication a where a.id = :id")
    Optional<ProgramEnrollmentApplication> findLockedById(@Param("id") Long id);

    @Query("""
            select a.id from ProgramEnrollmentApplication a
            where a.status = com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus.PENDING
              and a.requestedAt < :cutoff
            order by a.id
            """)
    List<Long> findIdsOfPendingRequestedBefore(@Param("cutoff") java.time.LocalDateTime cutoff);

    @Query("""
            select a.id from ProgramEnrollmentApplication a
            where a.status = com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus.APPROVED
              and a.admissionInvoiceId is not null and a.programCohort.admissionEnd < :today
            order by a.id
            """)
    List<Long> findIdsOfApprovedWithAdmissionClosedBefore(@Param("today") java.time.LocalDate today);

    @Query("""
            select a.admissionInvoiceId from ProgramEnrollmentApplication a
            where a.id = :id and a.status = com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus.APPROVED
              and a.admissionInvoiceId is not null and a.programCohort.admissionEnd < :today
            """)
    Optional<Long> findAdmissionInvoiceIdOfApprovedWithAdmissionClosedBefore(@Param("id") Long id, @Param("today") java.time.LocalDate today);

    @Query("""
            select a from ProgramEnrollmentApplication a
            where a.student.id = :studentId and a.admissionInvoiceId is not null
              and a.status = com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus.EXPIRED
              and a.programCohort.admissionEnd >= :paidOn
              and not exists (select other.id from ProgramEnrollmentApplication other
                  where other.student = a.student and other.program = a.program
                    and other.status in (com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus.PENDING,
                                         com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus.APPROVED))
              and not exists (select enrollment.id from ProgramEnrollment enrollment
                  where enrollment.student = a.student and enrollment.program = a.program
                    and enrollment.status in (com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus.ENROLLED,
                                              com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus.PAUSED))
            order by a.id
            """)
    List<ProgramEnrollmentApplication> findExpiredAdmissionsPayableOn(
            @Param("studentId") Long studentId, @Param("paidOn") java.time.LocalDate paidOn);

    @Query("""
            select a.admissionInvoiceId from ProgramEnrollmentApplication a
            where a.student.id = :studentId and a.program.id = :programId
              and a.status = com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus.APPROVED
              and a.admissionInvoiceId is not null
            """)
    List<Long> findAdmissionInvoiceIdsOfApproved(@Param("studentId") Long studentId, @Param("programId") Long programId);
}
