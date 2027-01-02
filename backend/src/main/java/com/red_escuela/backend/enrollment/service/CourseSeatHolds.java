package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoicePort;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.CourseSeatHoldInvoiceCancellationPort;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.events.CourseSeatHeldForPaymentEvent;
import com.red_escuela.backend.enrollment.events.CourseSeatHoldExpiredEvent;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.red_escuela.backend.enrollment.dto.WaitlistKind;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class CourseSeatHolds {
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseSubjectSectionEnrollmentRepository sectionEnrollmentRepository;
    private final CourseEnrollmentApplicationRepository applicationRepository;
    private final CourseCatalogFinder courseCatalogFinder;
    private final CourseAdmissionInvoicePort invoicePort;
    private final CourseSeatHoldInvoiceCancellationPort invoiceCancellation;
    private final AdmissionInvoiceReceiptFinder receiptFinder;
    private final ObjectProvider<WaitlistPromoter> waitlistPromoter;
    private final ApplicationEventPublisher eventPublisher;
    private final AuditTrail auditTrail;
    private final Clock clock;
    private final Duration holdDuration;

    public CourseSeatHolds(CourseEnrollmentRepository enrollmentRepository,
            CourseSubjectSectionEnrollmentRepository sectionEnrollmentRepository,
            CourseEnrollmentApplicationRepository applicationRepository, CourseCatalogFinder courseCatalogFinder,
            CourseAdmissionInvoicePort invoicePort, CourseSeatHoldInvoiceCancellationPort invoiceCancellation,
            AdmissionInvoiceReceiptFinder receiptFinder, ObjectProvider<WaitlistPromoter> waitlistPromoter,
            ApplicationEventPublisher eventPublisher, AuditTrail auditTrail, Clock clock,
            @Value("${app.enrollment.course-seat-hold-hours:72}") long holdHours) {
        this.enrollmentRepository = enrollmentRepository;
        this.sectionEnrollmentRepository = sectionEnrollmentRepository;
        this.applicationRepository = applicationRepository;
        this.courseCatalogFinder = courseCatalogFinder;
        this.invoicePort = invoicePort;
        this.invoiceCancellation = invoiceCancellation;
        this.receiptFinder = receiptFinder;
        this.waitlistPromoter = waitlistPromoter;
        this.eventPublisher = eventPublisher;
        this.auditTrail = auditTrail;
        this.clock = clock;
        this.holdDuration = Duration.ofHours(holdHours);
    }

    @Transactional
    public boolean holdSeatUntilElapsedMonthsArePaid(CourseEnrollment enrollment, String sectionOverrides) {
        LocalDate courseStart = courseCatalogFinder.findEditionDates(enrollment.getAcademicOfferingCycleId())
                .map(CourseEditionDatesView::startDate).orElse(null);
        if (courseStart == null || courseStart.isAfter(LocalDate.now(clock))) {
            return false;
        }
        List<CourseAdmissionInvoiceView> invoices = invoicePort.issueOrReuseCourseAdmissionInvoices(enrollment.getStudent().getId(),
                enrollment.courseId(), enrollment.getAcademicOfferingCycleId(), courseStart, enrollment.getCourse().getDurationMonths());
        if (invoices.isEmpty()) {
            return false;
        }
        CourseEnrollmentApplication application = applicationRepository.findActiveByCourseEnrollmentId(enrollment.getId())
                .stream().findFirst().orElseGet(() -> newApplicationOf(enrollment, sectionOverrides));
        invoices.forEach(invoice -> application.getAdmissionInvoiceIds().add(invoice.invoiceId()));
        application.setInvoiceId(invoices.getLast().invoiceId());
        applicationRepository.save(application);
        if (invoices.stream().noneMatch(CourseAdmissionInvoiceView::payable)) {
            return false;
        }
        LocalDateTime dueAt = LocalDateTime.now(clock).plus(holdDuration);
        enrollment.holdSeatUntil(dueAt);
        enrollmentRepository.save(enrollment);
        suspendModuleEnrollments(enrollment);
        eventPublisher.publishEvent(CourseSeatHeldForPaymentEvent.heldFor(enrollment.getId(), enrollment.getStudent().getPerson().getId(),
                enrollment.getCourse().getName(), dueAt));
        return true;
    }

    public List<Long> findExpiredSeatHoldIds() {
        return enrollmentRepository.findIdsOfExpiredSeatHolds(LocalDateTime.now(clock));
    }

    @Transactional
    public void releaseExpiredSeat(Long enrollmentId) {
        Long editionId = enrollmentRepository.findById(enrollmentId).orElseThrow().getAcademicOfferingCycleId();
        courseCatalogFinder.lockEdition(editionId);
        CourseEnrollment enrollment = enrollmentRepository.findByIdForUpdate(enrollmentId).orElseThrow();
        if (!enrollment.isSeatHeld() || enrollment.getSeatHeldUntil().isAfter(LocalDateTime.now(clock))
                || hasPaymentStillBeingProcessed(enrollmentId) || hasSettledEveryCharge(enrollmentId)) {
            return;
        }
        enrollment.setStatus(EnrollmentStatus.WAITLIST_EXPIRED);
        enrollmentRepository.save(enrollment);
        suspendModuleEnrollments(enrollment);
        releaseChargesOfExpiredSeat(enrollment);
        auditTrail.record(new AuditRecord(AuditAction.WAITLIST_EXPIRED, AuditEntityType.COURSE_ENROLLMENT, enrollmentId,
                "WAITLISTED", "WAITLIST_EXPIRED", null));
        eventPublisher.publishEvent(CourseSeatHoldExpiredEvent.expiredFor(enrollmentId, enrollment.getStudent().getPerson().getId(),
                enrollment.getCourse().getName()));
        waitlistPromoter.getObject().promoteNext(WaitlistKind.COURSE, editionId);
    }

    @Transactional
    public void cancelChargesOfReleasedSeat(Long enrollmentId) {
        for (CourseEnrollmentApplication application : applicationRepository.findActiveByCourseEnrollmentId(enrollmentId)) {
            invoiceCancellation.cancelUnpaidInvoicesOfReleasedSeat(application.coveredInvoiceIds());
        }
    }

    private void releaseChargesOfExpiredSeat(CourseEnrollment enrollment) {
        for (CourseEnrollmentApplication application : applicationRepository.findActiveByCourseEnrollmentId(enrollment.getId())) {
            invoiceCancellation.releaseChargesOfExpiredSeat(application.coveredInvoiceIds(), enrollment.getCourse().getName());
        }
    }

    private boolean hasPaymentStillBeingProcessed(Long enrollmentId) {
        return applicationRepository.findActiveByCourseEnrollmentId(enrollmentId).stream()
                .flatMap(application -> application.coveredInvoiceIds().stream())
                .anyMatch(this::isPaymentStillBeingProcessed);
    }

    private boolean isPaymentStillBeingProcessed(Long invoiceId) {
        return receiptFinder.isLatestReceiptPendingReviewOrApproved(invoiceId)
                && !invoicePort.areCourseAdmissionInvoicesSettled(List.of(invoiceId));
    }

    private boolean hasSettledEveryCharge(Long enrollmentId) {
        return applicationRepository.findActiveByCourseEnrollmentId(enrollmentId).stream()
                .anyMatch(application -> invoicePort.areCourseAdmissionInvoicesSettled(application.coveredInvoiceIds()));
    }

    private void suspendModuleEnrollments(CourseEnrollment enrollment) {
        for (CourseSubjectSectionEnrollment sub : sectionEnrollmentRepository.findByCourseEnrollmentId(enrollment.getId())) {
            if (sub.getStatus() == EnrollmentStatus.ENROLLED || sub.getStatus() == EnrollmentStatus.WAITLISTED) {
                sub.setStatus(EnrollmentStatus.WITHDRAWN);
                sub.setDroppedAt(LocalDateTime.now(clock));
                sectionEnrollmentRepository.save(sub);
            }
        }
    }

    private static CourseEnrollmentApplication newApplicationOf(CourseEnrollment enrollment, String sectionOverrides) {
        CourseEnrollmentApplication application = new CourseEnrollmentApplication();
        application.setStudent(enrollment.getStudent());
        application.setCourse(enrollment.getCourse());
        application.setAcademicOfferingCycleId(enrollment.getAcademicOfferingCycleId());
        application.setAgreedPriceVersionId(enrollment.getAgreedPriceVersionId());
        application.setSectionOverrides(sectionOverrides);
        application.setCourseEnrollment(enrollment);
        return application;
    }
}
