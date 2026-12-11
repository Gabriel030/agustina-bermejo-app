package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.enrollment.api.CourseAdmissionChargePreview;
import com.red_escuela.backend.enrollment.api.CourseAdmissionChargePreviewPort;
import com.red_escuela.backend.enrollment.dto.CourseAdmissionPreviewResponse;
import com.red_escuela.backend.enrollment.exception.CourseAdmissionAlreadyChargedException;
import com.red_escuela.backend.enrollment.exception.CourseAdmissionChargeRejectedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseAdmissionPreviewService {

    private final CourseCatalogFinder courseCatalogFinder;
    private final CourseAdmissionChargePreviewPort chargePreviewer;
    private final CurrentBillingModePort billingMode;

    public CourseAdmissionPreviewService(CourseCatalogFinder courseCatalogFinder, CourseAdmissionChargePreviewPort chargePreviewer,
                                         CurrentBillingModePort billingMode) {
        this.courseCatalogFinder = courseCatalogFinder;
        this.chargePreviewer = chargePreviewer;
        this.billingMode = billingMode;
    }

    @Transactional(readOnly = true)
    public CourseAdmissionPreviewResponse previewAdmissionCharge(Long studentId, Long courseId) {
        Long existingCourseId = courseCatalogFinder.findCourseEntity(courseId).getId();
        CourseAdmissionChargePreview preview = chargePreviewer.previewCourseAdmissionCharge(studentId, existingCourseId);
        return switch (preview.outcome()) {
            case CHARGEABLE -> new CourseAdmissionPreviewResponse(existingCourseId,
                    billingMode.currentMode() == BillingMode.FULL && !preview.amount().isZero(), preview.amount());
            case ALREADY_CHARGED -> throw new CourseAdmissionAlreadyChargedException(studentId, existingCourseId);
            case REJECTED -> throw new CourseAdmissionChargeRejectedException(preview.denials());
        };
    }
}
