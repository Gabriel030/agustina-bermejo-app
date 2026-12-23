package com.red_escuela.backend.graduation.certificate.regular.specialist;

import com.red_escuela.backend.graduation.certificate.regular.dto.RegularCertificateRequestResponse;
import com.red_escuela.backend.graduation.certificate.regular.entity.CertificateExceptionApproval;
import com.red_escuela.backend.graduation.certificate.regular.entity.RegularCertificateRequest;
import com.red_escuela.backend.shared.domain.Percentage;

final class RegularRequestResponses {

    private RegularRequestResponses() {
    }

    static RegularCertificateRequestResponse of(RegularCertificateRequest request, RegularEnrollmentFacts facts) {
        return of(request, facts.requestedStudent(), facts.titleName(), null, null, null);
    }

    static RegularCertificateRequestResponse of(RegularCertificateRequest request, RequestedStudent student, String programName,
                                                RegularDebtFacts debt, CertificateExceptionApproval openException, Percentage attendancePercent) {
        return new RegularCertificateRequestResponse(request.getId(), request.getStudentId(), student.name(), student.email(), student.dni(), programName,
                request.getKind(), request.enrollmentId(), request.getChannel(), request.getOutcome(), request.getReasons(),
                request.getRequestedAt(), request.getCertificateId(), request.getRejectionReason(),
                debt == null ? null : debt.totalDue(), debt == null ? null : debt.overdueInstallments(),
                debt == null ? null : debt.hasDebt(), openException == null ? null : openException.getId(),
                openException == null ? null : openException.getStatus(), openException == null ? null : openException.getValidUntil(), attendancePercent);
    }
}
