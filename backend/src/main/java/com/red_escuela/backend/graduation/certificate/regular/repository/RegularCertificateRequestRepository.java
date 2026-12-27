package com.red_escuela.backend.graduation.certificate.regular.repository;

import com.red_escuela.backend.graduation.certificate.regular.entity.RegularCertificateRequest;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularRequestOutcome;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegularCertificateRequestRepository extends JpaRepository<RegularCertificateRequest, Long>, JpaSpecificationExecutor<RegularCertificateRequest> {

    List<RegularCertificateRequest> findByOutcomeOrderByRequestedAtDesc(RegularRequestOutcome outcome);

    List<RegularCertificateRequest> findByStudentIdOrderByRequestedAtDesc(Long studentId);

    Optional<RegularCertificateRequest> findFirstByProgramEnrollmentIdAndOutcomeInOrderByRequestedAtDesc(Long programEnrollmentId, Collection<RegularRequestOutcome> outcomes);

    Optional<RegularCertificateRequest> findFirstByCourseEnrollmentIdAndOutcomeInOrderByRequestedAtDesc(Long courseEnrollmentId, Collection<RegularRequestOutcome> outcomes);

    Optional<RegularCertificateRequest> findFirstByProgramEnrollmentIdOrderByRequestedAtDescIdDesc(Long programEnrollmentId);

    Optional<RegularCertificateRequest> findFirstByCourseEnrollmentIdOrderByRequestedAtDescIdDesc(Long courseEnrollmentId);

    Optional<RegularCertificateRequest> findByIdAndStudentId(Long id, Long studentId);
}
