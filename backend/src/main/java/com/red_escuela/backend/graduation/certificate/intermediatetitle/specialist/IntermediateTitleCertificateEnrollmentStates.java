package com.red_escuela.backend.graduation.certificate.intermediatetitle.specialist;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;

final class IntermediateTitleCertificateEnrollmentStates {

    private IntermediateTitleCertificateEnrollmentStates() {
    }

    static boolean allowsRequests(ProgramEnrollmentStatus status) {
        return status == ProgramEnrollmentStatus.ENROLLED || status == ProgramEnrollmentStatus.COMPLETED;
    }
}
