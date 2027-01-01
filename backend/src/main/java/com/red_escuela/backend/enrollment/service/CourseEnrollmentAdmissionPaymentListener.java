package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoicePort;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.exception.InvalidSectionOverridesException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import com.red_escuela.backend.enrollment.events.CourseEnrollmentConfirmedByAdmissionPaymentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class CourseEnrollmentAdmissionPaymentListener {
    private static final Logger log = LoggerFactory.getLogger(CourseEnrollmentAdmissionPaymentListener.class);

    private final CourseEnrollmentApplicationRepository applicationRepository;
    private final CourseEnrollmentService courseEnrollmentService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final CourseAdmissionInvoicePort courseAdmissionInvoicePort;

    public CourseEnrollmentAdmissionPaymentListener(CourseEnrollmentApplicationRepository applicationRepository,
                                                    CourseEnrollmentService courseEnrollmentService, ApplicationEventPublisher eventPublisher, ObjectMapper objectMapper,
                                                    CourseAdmissionInvoicePort courseAdmissionInvoicePort) {
        this.courseAdmissionInvoicePort = courseAdmissionInvoicePort;
        this.applicationRepository = applicationRepository;
        this.courseEnrollmentService = courseEnrollmentService;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @ApplicationModuleListener
    public void confirmCourseEnrollmentOfPaidAdmission(AdmissionInvoicePaidEvent event) {
        List<CourseEnrollmentApplication> pending = applicationRepository.findLockedPendingByInvoiceId(event.invoiceId());
        if (pending.isEmpty()) {
            confirmHeldSeatOfPaidAdmission(event.invoiceId());
            return;
        }
        CourseEnrollmentApplication application = pending.get(0);
        List<Long> invoiceIds = application.coveredInvoiceIds();
        if (!courseAdmissionInvoicePort.areCourseAdmissionInvoicesSettled(invoiceIds)) {
            return;
        }
        CourseEnrollment enrollment = courseEnrollmentService.enrollSelfService(application.getStudent().getId(),
                new CreateCourseEnrollmentRequest(application.getCourse().getId(), deserializeOverrides(application.getSectionOverrides()),
                        application.getAcademicOfferingCycleId()));
        if (enrollment.getStatus() == EnrollmentStatus.ENROLLED && application.getAgreedPriceVersionId() != null) {
            enrollment.agreePriceVersion(application.getAgreedPriceVersionId());
        }
        application.setCourseEnrollment(enrollment);
        applicationRepository.save(application);
        invoiceIds.forEach(invoiceId -> eventPublisher.publishEvent(
                CourseEnrollmentConfirmedByAdmissionPaymentEvent.confirmedFor(invoiceId, enrollment.getId())));
        log.info("Inscripción a curso confirmada por el pago de la factura de admisión: solicitud={}, inscripcion={}, factura={}",
                application.getId(), enrollment.getId(), event.invoiceId());
    }

    private void confirmHeldSeatOfPaidAdmission(Long invoiceId) {
        List<CourseEnrollmentApplication> held = applicationRepository.findHeldByInvoiceId(invoiceId);
        if (held.isEmpty()) {
            return;
        }
        CourseEnrollmentApplication application = held.getFirst();
        List<Long> invoiceIds = application.coveredInvoiceIds();
        if (!courseAdmissionInvoicePort.areCourseAdmissionInvoicesSettled(invoiceIds)) {
            return;
        }
        Long enrollmentId = application.getCourseEnrollment().getId();
        if (courseEnrollmentService.confirmHeldSeat(enrollmentId)) {
            invoiceIds.forEach(coveredId -> eventPublisher.publishEvent(
                    CourseEnrollmentConfirmedByAdmissionPaymentEvent.confirmedFor(coveredId, enrollmentId)));
        }
    }

    private Map<Long, Long> deserializeOverrides(String sectionOverridesJson) {
        if (sectionOverridesJson == null || sectionOverridesJson.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(sectionOverridesJson, new TypeReference<Map<Long, Long>>() {
            });
        } catch (JacksonException e) {
            throw new InvalidSectionOverridesException(sectionOverridesJson, e);
        }
    }
}
