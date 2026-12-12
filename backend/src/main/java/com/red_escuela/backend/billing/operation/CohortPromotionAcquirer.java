package com.red_escuela.backend.billing.operation;

import com.red_escuela.backend.billing.entity.PaymentPlanSelection;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import org.springframework.stereotype.Service;

@Service
public class CohortPromotionAcquirer {
    private final CohortPromotionAcquisitionPort acquisitionPort;

    public CohortPromotionAcquirer(CohortPromotionAcquisitionPort acquisitionPort) {
        this.acquisitionPort = acquisitionPort;
    }

    public void acquireWhenEligible(ProgramEnrollmentBilling enrollment, PaymentPlanSelection selection) {
        acquisitionPort.acquireCohortPromotionWhenEligible(CohortPromotionAcquisitionRequest.forProgramEnrollment(enrollment.id(), enrollment.programId(),
                enrollment.cohortId(), enrollment.enrollmentDate().toLocalDate(), selection.getCreatedByPersonId()));
    }

    public void acquireWhenEligible(CourseEnrollmentBilling enrollment, PaymentPlanSelection selection) {
        acquisitionPort.acquireCohortPromotionWhenEligible(CohortPromotionAcquisitionRequest.forCourseEnrollment(enrollment.id(), enrollment.courseId(),
                enrollment.enrollmentDate(), selection.getCreatedByPersonId()));
    }
}
