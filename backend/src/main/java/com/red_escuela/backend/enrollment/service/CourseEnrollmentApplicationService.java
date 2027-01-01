package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.academicstructure.api.CourseEditionView;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoicePort;
import com.red_escuela.backend.enrollment.api.CourseAdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.CourseAdmissionReceiptSubmissionPort;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseEnrollmentApplication;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusPort;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusView;
import com.red_escuela.backend.enrollment.exception.PendingCourseEnrollmentApplicationException;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.enrollment.exception.InvalidSectionOverridesException;
import com.red_escuela.backend.enrollment.exception.DniRequiredException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import com.red_escuela.backend.enrollment.dto.CourseTransferReceiptForm;
import jakarta.persistence.EntityManager;

@Service
public class CourseEnrollmentApplicationService {
    private final StudentFinder studentFinder;
    private final CourseCatalogFinder courseCatalogFinder;
    private final CourseEnrollmentService courseEnrollmentService;
    private final CourseEnrollmentApplicationRepository courseEnrollmentApplicationRepository;
    private final CourseAdmissionInvoicePort courseAdmissionInvoicePort;
    private final CourseAdmissionReceiptSubmissionPort courseAdmissionReceiptSubmissionPort;
    private final CourseReceiptStatusPort courseReceiptStatusPort;
    private final EntityManager entityManager;
    private final ObjectMapper objectMapper;
    private final DebtBlockGuardPort debtBlockGuard;
    private final CourseAgreedPriceRecorder agreedPriceRecorder;

    private final CourseSeatHolds seatHolds;

    public CourseEnrollmentApplicationService(StudentFinder studentFinder, CourseCatalogFinder courseCatalogFinder,
            CourseEnrollmentService courseEnrollmentService,
            CourseEnrollmentApplicationRepository courseEnrollmentApplicationRepository,
            CourseAdmissionInvoicePort courseAdmissionInvoicePort, CourseAdmissionReceiptSubmissionPort courseAdmissionReceiptSubmissionPort,
            CourseReceiptStatusPort courseReceiptStatusPort, EntityManager entityManager,
            ObjectMapper objectMapper, DebtBlockGuardPort debtBlockGuard, CourseAgreedPriceRecorder agreedPriceRecorder,
            CourseSeatHolds seatHolds) {
        this.seatHolds = seatHolds;
        this.studentFinder = studentFinder;
        this.courseCatalogFinder = courseCatalogFinder;
        this.courseEnrollmentService = courseEnrollmentService;
        this.courseEnrollmentApplicationRepository = courseEnrollmentApplicationRepository;
        this.courseAdmissionInvoicePort = courseAdmissionInvoicePort;
        this.courseAdmissionReceiptSubmissionPort = courseAdmissionReceiptSubmissionPort;
        this.courseReceiptStatusPort = courseReceiptStatusPort;
        this.entityManager = entityManager;
        this.objectMapper = objectMapper;
        this.debtBlockGuard = debtBlockGuard;
        this.agreedPriceRecorder = agreedPriceRecorder;
    }

    @Transactional
    public CourseEnrollmentApplication requestWithPayment(Long studentId, CreateCourseEnrollmentRequest request,
            CourseTransferReceiptForm receipt, String idempotencyKey) {
        Student student = studentFinder.requireById(studentId);
        String dni = student.getPerson().getDni();
        if (dni == null || dni.isBlank()) {
            throw new DniRequiredException(student.getPerson().getId());
        }
        Course course = courseCatalogFinder.findCourseEntity(request.courseId());
        CourseEditionView edition = courseEnrollmentService.validateCanRequestAsStudent(student, course.getId(),
                request.academicOfferingCycleId());
        if (hasReceiptPendingReview(studentId, course.getId())) {
            throw new PendingCourseEnrollmentApplicationException(studentId, course.getId());
        }
        debtBlockGuard.verifyAllowedWhilePaying(studentId, DebtBlockContext.SUBJECT_ENROLLMENT, DebtBlockOverride.GENERAL,
                receipt == null || receipt.olderInvoiceIds() == null ? List.of() : receipt.olderInvoiceIds());

        List<CourseAdmissionInvoiceView> invoices = courseAdmissionInvoicePort.issueCourseAdmissionInvoices(studentId, course.getId(), edition.id(),
                courseStartOf(edition.id()), course.getDurationMonths());
        List<Long> invoiceIds = invoices.stream().map(CourseAdmissionInvoiceView::invoiceId).toList();
        List<Long> payableIds = invoices.stream().filter(CourseAdmissionInvoiceView::payable).map(CourseAdmissionInvoiceView::invoiceId).toList();
        CourseEnrollmentApplication application = new CourseEnrollmentApplication();
        application.setStudent(student);
        application.setCourse(course);
        application.setAcademicOfferingCycleId(edition.id());
        application.setAgreedPriceVersionId(agreedPriceRecorder.findPriceVersionIdAgreedNow(course.getId(), edition.id()));
        application.setSectionOverrides(serializeOverrides(request.sectionOverrides()));
        application.getAdmissionInvoiceIds().addAll(invoiceIds);
        application.setInvoiceId(invoiceIds.isEmpty() ? null : invoiceIds.getLast());
        if (payableIds.isEmpty()) {
            application.setCourseEnrollment(courseEnrollmentService.enrollSelfService(studentId, request.forEdition(edition.id())));
            invoiceIds.forEach(invoiceId -> courseAdmissionInvoicePort.assignInvoiceToCourseEnrollment(invoiceId, application.getCourseEnrollment().getId()));
            return courseEnrollmentApplicationRepository.save(application);
        }
        Long receiptId = courseAdmissionReceiptSubmissionPort.submitReceiptCoveringCourseAdmission(studentId, payableIds.getFirst(), receipt.file(),
                withOtherAdmissionInvoices(receipt.olderInvoiceIds(), payableIds), receipt.declaredAmount(), receipt.transferDate(), receipt.operationNumber(),
                receipt.originAccount(), receipt.holderName(), receipt.bankName(), idempotencyKey);
        CourseEnrollmentApplication saved = courseEnrollmentApplicationRepository.save(application);
        courseEnrollmentApplicationRepository.linkPaymentReceipt(saved.getId(), receiptId);
        entityManager.refresh(saved);
        attachReceiptStatus(saved, courseReceiptStatusPort.findByReceiptIds(List.of(receiptId)).get(receiptId));
        return saved;
    }

    private static List<Long> withOtherAdmissionInvoices(List<Long> olderInvoiceIds, List<Long> payableAdmissionIds) {
        List<Long> covered = new ArrayList<>(olderInvoiceIds == null ? List.of() : olderInvoiceIds);
        covered.addAll(payableAdmissionIds.subList(1, payableAdmissionIds.size()));
        return covered;
    }

    @Transactional
    public CourseEnrollment enrollByStaff(Long studentId, CreateCourseEnrollmentRequest request) {
        CourseEnrollment enrollment = courseEnrollmentService.enroll(studentId, request);
        if (enrollment.getStatus() != EnrollmentStatus.WAITLISTED) {
            seatHolds.holdSeatUntilElapsedMonthsArePaid(enrollment, serializeOverrides(request.sectionOverrides()));
            return enrollment;
        }
        Course course = enrollment.getCourse();
        Long invoiceId = courseAdmissionInvoicePort.issueCourseAdmissionInvoice(studentId, course.getId(),
                enrollment.getAcademicOfferingCycleId(), courseStartOf(enrollment.getAcademicOfferingCycleId())).invoiceId();
        if (invoiceId == null) {
            return enrollment;
        }
        CourseEnrollmentApplication application = new CourseEnrollmentApplication();
        application.setStudent(enrollment.getStudent());
        application.setCourse(course);
        application.setAcademicOfferingCycleId(enrollment.getAcademicOfferingCycleId());
        application.setSectionOverrides(serializeOverrides(request.sectionOverrides()));
        application.setInvoiceId(invoiceId);
        application.setCourseEnrollment(enrollment);
        courseEnrollmentApplicationRepository.save(application);
        return enrollment;
    }

    private LocalDate courseStartOf(Long editionId) {
        return courseCatalogFinder.findEditionDates(editionId).map(CourseEditionDatesView::startDate).orElse(null);
    }

    private void attachReceiptStatus(CourseEnrollmentApplication application, CourseReceiptStatusView receiptStatus) {
        if (receiptStatus != null) {
            application.setReceiptStatus(receiptStatus.status());
            application.setReceiptRejectionReason(receiptStatus.rejectionReason());
        }
    }

    private boolean hasReceiptPendingReview(Long studentId, Long courseId) {
        List<Long> receiptIds = courseEnrollmentApplicationRepository.findPaymentReceiptIdsByStudentIdAndCourseId(studentId, courseId);
        return courseReceiptStatusPort.findByReceiptIds(receiptIds).values().stream().anyMatch(CourseReceiptStatusView::isPendingReview);
    }

    public List<CourseEnrollmentApplication> listMine(Long studentId) {
        List<CourseEnrollmentApplication> applications = courseEnrollmentApplicationRepository.findByStudentIdOrderByIdDesc(studentId);
        List<Long> receiptIds = applications.stream().map(CourseEnrollmentApplication::getPaymentReceiptId).filter(Objects::nonNull).toList();
        Map<Long, CourseReceiptStatusView> statusByReceiptId = courseReceiptStatusPort.findByReceiptIds(receiptIds);
        applications.stream().filter(application -> application.getPaymentReceiptId() != null)
                .forEach(application -> attachReceiptStatus(application, statusByReceiptId.get(application.getPaymentReceiptId())));
        return applications;
    }

    private String serializeOverrides(Map<Long, Long> sectionOverrides) {
        if (sectionOverrides == null || sectionOverrides.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(sectionOverrides);
        } catch (JacksonException e) {
            throw new InvalidSectionOverridesException(String.valueOf(sectionOverrides), e);
        }
    }
}
