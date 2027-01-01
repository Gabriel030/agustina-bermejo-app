package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.enrollment.dto.WaitlistKind;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentApplicationRepository;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseWaitlistQueueRow;
import com.red_escuela.backend.enrollment.repository.WaitlistEnrollmentStudentRow;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional
public class CourseWaitlistQueue implements WaitlistQueue {

    private static final List<EnrollmentStatus> OCCUPYING = EnrollmentStatus.attending();

    private static final DateTimeFormatter EDITION_START_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final CourseEnrollmentRepository repository;
    private final CourseCatalogFinder courseCatalogFinder;
    private final CourseSubjectSectionEnrollmentRepository sectionEnrollmentRepository;
    private final CourseEnrollmentApplicationRepository applicationRepository;
    private final AdmissionInvoiceReceiptFinder admissionInvoiceReceiptFinder;
    private final CourseAgreedPriceRecorder agreedPriceRecorder;

    private final CourseSeatHolds seatHolds;

    public CourseWaitlistQueue(CourseEnrollmentRepository repository, CourseCatalogFinder courseCatalogFinder,
                               CourseSubjectSectionEnrollmentRepository sectionEnrollmentRepository,
                               CourseEnrollmentApplicationRepository applicationRepository,
                               AdmissionInvoiceReceiptFinder admissionInvoiceReceiptFinder,
                               CourseAgreedPriceRecorder agreedPriceRecorder,
                               CourseSeatHolds seatHolds) {
        this.agreedPriceRecorder = agreedPriceRecorder;
        this.seatHolds = seatHolds;
        this.sectionEnrollmentRepository = sectionEnrollmentRepository;
        this.applicationRepository = applicationRepository;
        this.admissionInvoiceReceiptFinder = admissionInvoiceReceiptFinder;
        this.repository = repository;
        this.courseCatalogFinder = courseCatalogFinder;
    }

    @Override
    public WaitlistKind kind() {
        return WaitlistKind.COURSE;
    }

    @Override
    public AuditEntityType auditEntityType() {
        return AuditEntityType.COURSE_ENROLLMENT;
    }

    @Override
    public List<WaitlistQueueSnapshot> findQueues(Long queueId, Long termId) {
        return repository.findWaitlistQueueRows(queueId, termId, OCCUPYING, EnrollmentStatus.WAITLISTED).stream()
                .map(row -> new WaitlistQueueSnapshot(row.getId(), editionNameOf(row),
                        WaitlistQueueTermName.of(row.getTermDescription(), row.getTermYear()),
                        row.getCapacity(), row.getOccupied(), row.getWaiting(), deadlineOf(row)))
                .toList();
    }

    @Override
    public List<WaitlistCandidate> findWaitingCandidates(Long queueId) {
        return repository.findWaitlistEntryRows(queueId, EnrollmentStatus.WAITLISTED).stream()
                .map(row -> new WaitlistCandidate(kind(), row.getEnrollmentId(), row.getStudentId(), row.getFullName(),
                        row.getDocumentNumber(), row.getJoinedAt(), null, null, null, null, row.getPrioritizedAt()))
                .toList();
    }

    @Override
    public Set<Long> findQueueIdsWithWaitingPerson(String text) {
        return Set.copyOf(repository.findWaitlistQueueIdsByPerson(WaitlistPersonPattern.of(text), EnrollmentStatus.WAITLISTED));
    }

    @Override
    public Map<Long, Long> findStudentIdByEnrollmentId(Long queueId) {
        return repository.findWaitlistEnrollmentStudentRows(queueId).stream()
                .collect(Collectors.toMap(WaitlistEnrollmentStudentRow::getEnrollmentId, WaitlistEnrollmentStudentRow::getStudentId));
    }

    private static String editionNameOf(CourseWaitlistQueueRow row) {
        return row.getEditionStart() == null ? row.getName()
                : row.getName() + " - inicio " + EDITION_START_FORMAT.format(row.getEditionStart());
    }

    private LocalDate deadlineOf(CourseWaitlistQueueRow row) {
        LocalDate editionStart = Optional.ofNullable(row.getEditionStart())
                .orElseGet(() -> Optional.ofNullable(row.getTermStart()).map(LocalDateTime::toLocalDate).orElse(null));
        if (row.getWaitlistDeadlineOffsetDays() == null || editionStart == null) {
            return null;
        }
        return editionStart.plusDays(row.getWaitlistDeadlineOffsetDays());
    }

    @Override
    public void lock(Long queueId) {
        courseCatalogFinder.lockEdition(queueId);
    }

    @Override
    public boolean isOpenForPromotion(Long queueId) {
        return true;
    }

    @Override
    public boolean promote(Long enrollmentId) {
        CourseEnrollment next = repository.findById(enrollmentId).orElseThrow();
        next.agreePriceVersion(agreedPriceRecorder.findPriceVersionIdAgreedNow(next.courseId(), next.getAcademicOfferingCycleId()));
        if (seatHolds.holdSeatUntilElapsedMonthsArePaid(next, null)) {
            return false;
        }
        next.setStatus(EnrollmentStatus.ENROLLED);
        repository.save(next);
        return true;
    }

    @Override
    public Optional<WaitlistEntryOwner> findOwner(Long enrollmentId) {
        return repository.findById(enrollmentId)
                .map(e -> new WaitlistEntryOwner(e.getAcademicOfferingCycleId(), e.getStudent().getPerson().getId()));
    }

    @Override
    public void markPrioritized(Long enrollmentId, LocalDateTime at) {
        CourseEnrollment entry = repository.findById(enrollmentId).orElseThrow();
        entry.setWaitlistPrioritizedAt(at);
        repository.save(entry);
    }

    @Override
    public void remove(Long enrollmentId) {
        CourseEnrollment entry = repository.findById(enrollmentId).orElseThrow();
        entry.setStatus(EnrollmentStatus.WITHDRAWN);
        repository.save(entry);
        sectionEnrollmentRepository.findByCourseEnrollmentId(enrollmentId).stream()
                .filter(sub -> sub.getStatus() == EnrollmentStatus.WAITLISTED)
                .forEach(sub -> {
                    sub.setStatus(EnrollmentStatus.WITHDRAWN);
                    sectionEnrollmentRepository.save(sub);
                });
    }

    @Override
    public boolean hasReceiptBlockingRemoval(Long enrollmentId) {
        return applicationRepository.findInvoiceIdsByCourseEnrollmentId(enrollmentId).stream()
                .anyMatch(admissionInvoiceReceiptFinder::isLatestReceiptPendingReviewOrApproved);
    }
}
