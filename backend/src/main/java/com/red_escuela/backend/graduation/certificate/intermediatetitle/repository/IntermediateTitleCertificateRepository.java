package com.red_escuela.backend.graduation.certificate.intermediatetitle.repository;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificate;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitleCertificateStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface IntermediateTitleCertificateRepository extends JpaRepository<IntermediateTitleCertificate, Long> {

    boolean existsByCode(String code);

    boolean existsByProgramEnrollmentIdAndIntermediateTitleIdAndStatus(Long programEnrollmentId, Long intermediateTitleId,
                                                                       IntermediateTitleCertificateStatus status);

    Optional<IntermediateTitleCertificate> findByIdAndStudentId(Long id, Long studentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from IntermediateTitleCertificate c where c.id = :id")
    Optional<IntermediateTitleCertificate> findByIdForUpdate(@Param("id") Long id);
}
