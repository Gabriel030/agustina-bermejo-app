package com.red_escuela.backend.graduation.certificate.intermediatetitle.repository;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateRequestStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface IntermediateTitleCertificateRequestRepository extends JpaRepository<IntermediateTitleCertificateRequest, Long> {

    boolean existsByProgramEnrollmentIdAndIntermediateTitleIdAndStatus(Long programEnrollmentId, Long intermediateTitleId,
                                                                       IntermediateTitleCertificateRequestStatus status);

    List<IntermediateTitleCertificateRequest> findByStudentIdOrderByRequestedAtDescIdDesc(Long studentId);

    @Query("select r from IntermediateTitleCertificateRequest r where (:status is null or r.status = :status)"
            + " order by r.requestedAt asc, r.id asc")
    List<IntermediateTitleCertificateRequest> findByOptionalStatus(@Param("status") IntermediateTitleCertificateRequestStatus status,
                                                                   Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from IntermediateTitleCertificateRequest r where r.id = :id")
    Optional<IntermediateTitleCertificateRequest> findByIdForUpdate(@Param("id") Long id);
}
