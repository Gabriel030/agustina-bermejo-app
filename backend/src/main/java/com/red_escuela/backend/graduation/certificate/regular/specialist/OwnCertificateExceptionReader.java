package com.red_escuela.backend.graduation.certificate.regular.specialist;

import com.red_escuela.backend.graduation.certificate.regular.dto.CertificateExceptionResponse;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularityKind;
import com.red_escuela.backend.graduation.certificate.regular.repository.CertificateExceptionApprovalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class OwnCertificateExceptionReader {

    private final CertificateExceptionApprovalRepository repository;
    private final RegularEnrollmentFactsFinder factsFinder;
    private final CertificateExceptionResponses responses;

    public OwnCertificateExceptionReader(CertificateExceptionApprovalRepository repository, RegularEnrollmentFactsFinder factsFinder,
                                         CertificateExceptionResponses responses) {
        this.repository = repository;
        this.factsFinder = factsFinder;
        this.responses = responses;
    }

    @Transactional(readOnly = true)
    public Optional<CertificateExceptionResponse> latestOf(Long enrollmentId, Long studentId) {
        factsFinder.findOwnedBy(RegularityKind.PROGRAM, enrollmentId, studentId);
        return repository.findFirstByProgramEnrollmentIdAndStudentIdOrderByIdDesc(enrollmentId, studentId).map(responses::of);
    }
}
