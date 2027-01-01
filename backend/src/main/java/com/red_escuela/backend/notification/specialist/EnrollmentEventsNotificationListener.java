package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.enrollment.events.CourseSeatHoldExpiredEvent;
import com.red_escuela.backend.enrollment.events.CourseSeatHeldForPaymentEvent;
import com.red_escuela.backend.notification.domain.CourseSeatHoldExpiredNotification;
import com.red_escuela.backend.notification.domain.CourseSeatHeldForPaymentNotification;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.notification.domain.EnrollmentFeeExemptionRevokedNotification;
import com.red_escuela.backend.notification.domain.EnrollmentFeeExemptionGrantedNotification;
import com.red_escuela.backend.notification.domain.DirectorApprovalRequestRejectedNotification;
import com.red_escuela.backend.notification.domain.DirectorApprovalRequestApprovedNotification;
import com.red_escuela.backend.notification.domain.CourseWaitlistExpiredNotification;
import com.red_escuela.backend.enrollment.events.CourseWaitlistExpiredEvent;
import com.red_escuela.backend.enrollment.events.DirectorApprovalRequestApprovedEvent;
import com.red_escuela.backend.enrollment.events.DirectorApprovalRequestRejectedEvent;
import com.red_escuela.backend.enrollment.events.EnrollmentFeeExemptionGrantedEvent;
import com.red_escuela.backend.enrollment.events.EnrollmentFeeExemptionRevokedEvent;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import jakarta.persistence.EntityManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentEventsNotificationListener {
    static final String NOTIFY_WAITLIST_EXPIRATION_HANDLER = "EnrollmentEventsNotificationListener.notifyWaitlistExpiration";
    static final String NOTIFY_COURSE_SEAT_HELD_HANDLER = "EnrollmentEventsNotificationListener.notifyCourseSeatHeld";
    static final String NOTIFY_COURSE_SEAT_HOLD_EXPIRED_HANDLER = "EnrollmentEventsNotificationListener.notifyCourseSeatHoldExpired";
    static final String NOTIFY_DIRECTOR_APPROVAL_HANDLER = "EnrollmentEventsNotificationListener.notifyDirectorApproval";
    static final String NOTIFY_DIRECTOR_REJECTION_HANDLER = "EnrollmentEventsNotificationListener.notifyDirectorRejection";
    static final String NOTIFY_FEE_EXEMPTION_GRANTED_HANDLER = "EnrollmentEventsNotificationListener.notifyFeeExemptionGranted";
    static final String NOTIFY_FEE_EXEMPTION_REVOKED_HANDLER = "EnrollmentEventsNotificationListener.notifyFeeExemptionRevoked";
    private final ProcessedEffectGuard effectGuard;
    private final ApplicationEventPublisher eventPublisher;
    private final EntityManager entityManager;
    private final CurrentBillingModePort billingMode;

    public EnrollmentEventsNotificationListener(ProcessedEffectGuard effectGuard, ApplicationEventPublisher eventPublisher, EntityManager entityManager,
                                              CurrentBillingModePort billingMode) {
        this.effectGuard = effectGuard;
        this.eventPublisher = eventPublisher;
        this.entityManager = entityManager;
        this.billingMode = billingMode;
    }

    @ApplicationModuleListener
    public void notifyWaitlistExpiration(CourseWaitlistExpiredEvent event) {
        effectGuard.runEffectOnce(DerivedEventIdentity.of(event), NOTIFY_WAITLIST_EXPIRATION_HANDLER, () -> eventPublisher.publishEvent(new CourseWaitlistExpiredNotification(event.enrollmentId(), personOf(event.studentPersonId()), event.courseName())));
    }

    @ApplicationModuleListener
    public void notifyCourseSeatHeld(CourseSeatHeldForPaymentEvent event) {
        effectGuard.runEffectOnce(DerivedEventIdentity.of(event), NOTIFY_COURSE_SEAT_HELD_HANDLER, () -> eventPublisher.publishEvent(new CourseSeatHeldForPaymentNotification(event.enrollmentId(), personOf(event.studentPersonId()), event.courseName(), event.dueAt())));
    }

    @ApplicationModuleListener
    public void notifyCourseSeatHoldExpired(CourseSeatHoldExpiredEvent event) {
        effectGuard.runEffectOnce(DerivedEventIdentity.of(event), NOTIFY_COURSE_SEAT_HOLD_EXPIRED_HANDLER, () -> eventPublisher.publishEvent(new CourseSeatHoldExpiredNotification(event.enrollmentId(), personOf(event.studentPersonId()), event.courseName())));
    }

    @ApplicationModuleListener
    public void notifyDirectorApproval(DirectorApprovalRequestApprovedEvent event) {
        effectGuard.runEffectOnce(DerivedEventIdentity.of(event), NOTIFY_DIRECTOR_APPROVAL_HANDLER, () -> eventPublisher.publishEvent(new DirectorApprovalRequestApprovedNotification(event.requestId(), event.description(), event.decisionNotes(),
                personOf(event.studentPersonId()), personOf(event.requestedByPersonId()))));
    }

    @ApplicationModuleListener
    public void notifyDirectorRejection(DirectorApprovalRequestRejectedEvent event) {
        effectGuard.runEffectOnce(DerivedEventIdentity.of(event), NOTIFY_DIRECTOR_REJECTION_HANDLER, () -> eventPublisher.publishEvent(new DirectorApprovalRequestRejectedNotification(event.requestId(), event.description(), event.decisionNotes(),
                personOf(event.studentPersonId()), personOf(event.requestedByPersonId()))));
    }

    @ApplicationModuleListener
    public void notifyFeeExemptionGranted(EnrollmentFeeExemptionGrantedEvent event) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return;
        }
        effectGuard.runEffectOnce(DerivedEventIdentity.of(event), NOTIFY_FEE_EXEMPTION_GRANTED_HANDLER, () -> eventPublisher.publishEvent(new EnrollmentFeeExemptionGrantedNotification(event.programEnrollmentId(), personOf(event.studentPersonId()))));
    }

    @ApplicationModuleListener
    public void notifyFeeExemptionRevoked(EnrollmentFeeExemptionRevokedEvent event) {
        if (billingMode.currentMode() != BillingMode.FULL) {
            return;
        }
        effectGuard.runEffectOnce(DerivedEventIdentity.of(event), NOTIFY_FEE_EXEMPTION_REVOKED_HANDLER, () -> eventPublisher.publishEvent(new EnrollmentFeeExemptionRevokedNotification(event.programEnrollmentId(), personOf(event.studentPersonId()))));
    }

    private Person personOf(Long personId) {
        return personId == null ? null : entityManager.getReference(Person.class, personId);
    }
}
