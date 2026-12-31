package com.red_escuela.backend.attendance.entity;
import com.red_escuela.backend.attendance.exception.AttendanceAlreadyRecordedException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;

@Getter
@Setter
@Entity
@Table(name = "attendance")
public class Attendance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_section_enrollment_id")
    private CourseSubjectSectionEnrollment courseSubjectSectionEnrollment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_section_enrollment_id")
    private SubjectSectionEnrollment programSubjectSectionEnrollment;

    @Column(name = "class_date", nullable = false)
    private LocalDate classDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AttendanceStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by_id")
    private Instructor recordedBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recorded_by_person_id")
    private Person recordedByPerson;

    @Column(name = "justification_reason", length = 500)
    private String justificationReason;

    @Column(name = "justification_attachment_url")
    private String justificationAttachmentUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "justified_by_id")
    private Person justifiedBy;

    @Column(name = "justified_at")
    private LocalDateTime justifiedAt;

    @Column(name = "justification_rejection_reason", length = 500)
    private String justificationRejectionReason;

    @Column(name = "justification_rejected_at")
    private LocalDateTime justificationRejectedAt;

    @Column(name = "justification_recorded_by_staff", nullable = false)
    private boolean justificationRecordedByStaff;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "justification_previous_absence_type_id")
    private AbsenceType justificationPreviousAbsenceType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "absence_type_id")
    private AbsenceType absenceType;

    @PrePersist
    @PreUpdate
    private void validateSingleEnrollmentTarget() {
        if (this.status != null && !isAbsenceRecord()) {
            this.absenceType = null;
        }
        if (this.status != AttendanceStatus.ABSENT) {
            this.justificationRejectionReason = null;
            this.justificationRejectedAt = null;
        }
        boolean hasCourse = this.courseSubjectSectionEnrollment != null;
        boolean hasProgram = this.programSubjectSectionEnrollment != null;
        if (hasCourse == hasProgram) {
            throw new IllegalStateException("Attendance must reference exactly one enrollment: course OR program.");
        }
    }

    public boolean isAbsenceRecord() {
        return status == AttendanceStatus.ABSENT || status == AttendanceStatus.JUSTIFICATION_PENDING;
    }

    public Long studentId() {
        return programSubjectSectionEnrollment != null
                ? programSubjectSectionEnrollment.getStudent().getId()
                : courseSubjectSectionEnrollment.getStudent().getId();
    }

    public boolean belongsTo(Student student) {
        Student owner = programSubjectSectionEnrollment != null
                ? programSubjectSectionEnrollment.getStudent()
                : courseSubjectSectionEnrollment.getStudent();
        return owner.getId().equals(student.getId());
    }

    public void applyApprovedChange(AttendanceStatus requestedStatus) {
        requestedStatus.requireRecordableByInstructor();
        status = requestedStatus;
    }

    public void justify() {
        if (isAbsenceRecord()) {
            justificationPreviousAbsenceType = absenceType;
        }
        status = AttendanceStatus.JUSTIFIED;
    }

    public void reopenJustification() {
        boolean wasApproved = status == AttendanceStatus.JUSTIFIED;
        status = justificationRecordedByStaff ? AttendanceStatus.ABSENT : AttendanceStatus.JUSTIFICATION_PENDING;
        if (wasApproved) {
            absenceType = justificationPreviousAbsenceType;
        }
        if (justificationRecordedByStaff) {
            justificationReason = null;
            justificationAttachmentUrl = null;
            justificationRecordedByStaff = false;
        }
        justifiedBy = null;
        justifiedAt = null;
        justificationRejectionReason = null;
        justificationRejectedAt = null;
    }

    public void revertApprovedChange(AttendanceStatus previousStatus) {
        status = previousStatus;
    }

    public void record(AttendanceStatus newStatus) {
        newStatus.requireRecordableByInstructor();
        if (status != null && status != newStatus) {
            Long enrollmentId = programSubjectSectionEnrollment != null
                    ? programSubjectSectionEnrollment.getId() : courseSubjectSectionEnrollment.getId();
            throw new AttendanceAlreadyRecordedException(enrollmentId, String.valueOf(classDate));
        }
        status = newStatus;
    }

    public boolean isRecordableByInstructor() {
        return status == AttendanceStatus.PRESENT || status == AttendanceStatus.ABSENT || status == AttendanceStatus.LATE;
    }

    public boolean wasRecordedBy(Instructor instructor) {
        return recordedBy != null && recordedBy.getId().equals(instructor.getId());
    }

    public boolean wasRecordedBy(Person person) {
        return recordedByPerson != null && recordedByPerson.getId().equals(person.getId());
    }

    public AttendanceStatus correct(AttendanceStatus newStatus) {
        newStatus.requireRecordableByInstructor();
        AttendanceStatus previous = status;
        status = newStatus;
        return previous;
    }
}
