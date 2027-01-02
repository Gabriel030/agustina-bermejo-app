package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.enrollment.exception.CourseEditionNotAvailableException;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionStartView;
import com.red_escuela.backend.enrollment.api.CourseAdmissionChargePreview;
import com.red_escuela.backend.enrollment.api.CourseAdmissionChargePreviewPort;
import com.red_escuela.backend.enrollment.dto.CourseAdmissionPreviewResponse;
import com.red_escuela.backend.enrollment.exception.CourseAdmissionAlreadyChargedException;
import com.red_escuela.backend.enrollment.exception.CourseAdmissionChargeRejectedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class CourseAdmissionPreviewService {

    private final CourseCatalogFinder courseCatalogFinder;
    private final CourseAdmissionChargePreviewPort chargePreviewer;
    private final CurrentBillingModePort billingMode;
    private final Clock clock;

    public CourseAdmissionPreviewService(CourseCatalogFinder courseCatalogFinder, CourseAdmissionChargePreviewPort chargePreviewer,
                                         CurrentBillingModePort billingMode, Clock clock) {
        this.courseCatalogFinder = courseCatalogFinder;
        this.chargePreviewer = chargePreviewer;
        this.billingMode = billingMode;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public CourseAdmissionPreviewResponse previewAdmissionCharge(Long studentId, Long courseId, Long academicOfferingCycleId) {
        Course course = courseCatalogFinder.findCourseEntity(courseId);
        Long existingCourseId = course.getId();
        Optional<CourseEditionStartView> edition = chosenEditionOf(existingCourseId, academicOfferingCycleId);
        CourseAdmissionChargePreview preview = chargePreviewer.previewCourseAdmissionCharge(studentId, existingCourseId,
                edition.map(CourseEditionStartView::editionId).orElse(null), edition.map(CourseEditionStartView::startDate).orElse(null),
                course.getDurationMonths());
        return switch (preview.outcome()) {
            case CHARGEABLE -> new CourseAdmissionPreviewResponse(existingCourseId,
                    billingMode.currentMode() == BillingMode.FULL && !preview.amount().isZero(), preview.amount(),
                    preview.installments().stream().map(charge -> charge.period().toString()).toList(),
                    preview.installments().stream().map(CourseAdmissionPreviewResponse.Installment::from).toList(),
                    preview.remainingInstallments().stream().map(CourseAdmissionPreviewResponse.Installment::from).toList());
            case ALREADY_CHARGED -> throw new CourseAdmissionAlreadyChargedException(studentId, existingCourseId);
            case REJECTED -> throw new CourseAdmissionChargeRejectedException(preview.denials());
        };
    }

    private Optional<CourseEditionStartView> chosenEditionOf(Long courseId, Long academicOfferingCycleId) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (academicOfferingCycleId == null) {
            return courseCatalogFinder.findEarliestOpenEdition(courseId, now);
        }
        if (courseCatalogFinder.findApprovedEditions(courseId, now).stream().noneMatch(edition -> edition.id().equals(academicOfferingCycleId))) {
            throw new CourseEditionNotAvailableException(courseId, academicOfferingCycleId);
        }
        return Optional.of(new CourseEditionStartView(academicOfferingCycleId,
                courseCatalogFinder.findEditionDates(academicOfferingCycleId).map(CourseEditionDatesView::startDate).orElse(null)));
    }
}
