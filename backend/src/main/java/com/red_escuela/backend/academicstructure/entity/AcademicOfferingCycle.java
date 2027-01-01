package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.exception.CycleNotEditableException;
import com.red_escuela.backend.academicstructure.exception.CycleNotPendingApprovalException;
import com.red_escuela.backend.identity.entity.Person;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "academic_offering_cycle")
public class AcademicOfferingCycle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "term_id", nullable = false)
    private Term term;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id")
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @Embedded
    private CourseEditionPeriod coursePeriod;

    @Enumerated(EnumType.STRING)
    @Column(name = "teaching_mode", length = 30)
    private TeachingMode teachingMode;

    @Column(name = "capacity")
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AcademicOfferingCycleStatus status = AcademicOfferingCycleStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private Person createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private Person decidedBy;

    @Column(name = "decided_at")
    private LocalDateTime decidedAt;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    public void assignCourse(Course course) {
        this.course = course;
        copyCourseSettings();
    }

    public void copyCourseSettings() {
        teachingMode = course.getTeachingMode();
        capacity = course.getCapacity();
    }

    public boolean isRegistrationOpenAt(LocalDateTime moment) {
        return coursePeriod == null || coursePeriod.isRegistrationOpenAt(moment);
    }

    public void adoptCourseRegistrationWindow(LocalDateTime previousStart, LocalDateTime previousEnd) {
        CourseEditionPeriod current = coursePeriod == null ? new CourseEditionPeriod(null, null, null, null) : coursePeriod;
        if (current.hasRegistrationWindow(previousStart, previousEnd)) {
            coursePeriod = current.withRegistrationWindow(course.getRegistrationStart(), course.getRegistrationEnd());
        }
    }

    public boolean isEditable() {
        return status == AcademicOfferingCycleStatus.DRAFT || status == AcademicOfferingCycleStatus.REJECTED;
    }

    public boolean wasApproved() {
        return status == AcademicOfferingCycleStatus.APPROVED || status == AcademicOfferingCycleStatus.CLOSED || status == AcademicOfferingCycleStatus.SUSPENDED;
    }

    public boolean isOpenForEnrollment() {
        return status == AcademicOfferingCycleStatus.APPROVED;
    }

    public void ensureEditable() {
        if (!isEditable()) {
            throw new CycleNotEditableException(id, status);
        }
    }

    public void submitForApproval() {
        ensureEditable();
        status = AcademicOfferingCycleStatus.PENDING_APPROVAL;
        decidedBy = null;
        decidedAt = null;
        rejectionReason = null;
    }

    public void approve(Person director, LocalDateTime decidedAt) {
        ensurePendingApproval();
        status = AcademicOfferingCycleStatus.APPROVED;
        this.decidedBy = director;
        this.decidedAt = decidedAt;
    }

    public void reject(Person director, String reason, LocalDateTime decidedAt) {
        ensurePendingApproval();
        status = AcademicOfferingCycleStatus.REJECTED;
        this.decidedBy = director;
        this.decidedAt = decidedAt;
        this.rejectionReason = reason;
    }

    private void ensurePendingApproval() {
        if (status != AcademicOfferingCycleStatus.PENDING_APPROVAL) {
            throw new CycleNotPendingApprovalException(id);
        }
    }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submitted_by")
    private Person submittedBy;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "decision_idempotency_key", length = 100)
    private String decisionIdempotencyKey;

    public void recordSubmission(Person submitter, LocalDateTime submittedAt) {
        this.submittedBy = submitter;
        this.submittedAt = submittedAt;
        this.decisionIdempotencyKey = null;
    }

    public void recordDecisionKey(String idempotencyKey) {
        this.decisionIdempotencyKey = idempotencyKey;
    }

    public boolean wasDecidedWithKey(String idempotencyKey) {
        return idempotencyKey != null && idempotencyKey.equals(decisionIdempotencyKey);
    }

    public Person submitterOrCreator() {
        return submittedBy != null ? submittedBy : createdBy;
    }

    public void overrideCourseSettings(TeachingMode requestedMode, Integer requestedCapacity) {
        if (requestedMode != null) {
            teachingMode = requestedMode;
        }
        if (requestedCapacity != null) {
            capacity = requestedCapacity;
        }
    }

    public void adoptCourseSettings(TeachingMode previousMode, Integer previousCapacity) {
        if (teachingMode == previousMode) {
            teachingMode = course.getTeachingMode();
        }
        if (java.util.Objects.equals(capacity, previousCapacity)) {
            capacity = course.getCapacity();
        }
    }

    public java.time.LocalDate effectiveStartDate() {
        return java.util.Optional.ofNullable(coursePeriod).map(CourseEditionPeriod::getStartDate)
                .orElseGet(() -> java.util.Optional.ofNullable(term.getStartDate()).map(LocalDateTime::toLocalDate).orElse(null));
    }

    public java.time.LocalDate effectiveEndDate() {
        return java.util.Optional.ofNullable(coursePeriod).map(CourseEditionPeriod::getEndDate)
                .orElseGet(() -> java.util.Optional.ofNullable(term.getEndDate()).map(LocalDateTime::toLocalDate).orElse(null));
    }

    public boolean hasRegistrationClosedAt(LocalDateTime moment) {
        return coursePeriod != null && coursePeriod.getRegistrationEnd() != null && coursePeriod.getRegistrationEnd().isBefore(moment);
    }

    public void closeRegistrationAt(LocalDateTime moment) {
        CourseEditionPeriod current = coursePeriod == null ? new CourseEditionPeriod(null, null, null, null) : coursePeriod;
        LocalDateTime closesAt = moment.minusSeconds(1);
        LocalDateTime opensAt = current.getRegistrationStart();
        coursePeriod = current.withRegistrationWindow(opensAt != null && opensAt.isAfter(closesAt) ? closesAt : opensAt, closesAt);
    }

    public boolean isSuspended() {
        return status == AcademicOfferingCycleStatus.SUSPENDED;
    }

    public void suspend() {
        status = AcademicOfferingCycleStatus.SUSPENDED;
    }

    public java.time.YearMonth lastDictatedMonthOn(java.time.LocalDate date) {
        java.time.LocalDate start = coursePeriod == null ? null : coursePeriod.getStartDate();
        return start != null && date.isBefore(start) ? java.time.YearMonth.from(start).minusMonths(1) : java.time.YearMonth.from(date);
    }
}
