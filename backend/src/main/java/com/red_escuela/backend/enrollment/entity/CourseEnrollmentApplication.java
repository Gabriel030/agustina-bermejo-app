package com.red_escuela.backend.enrollment.entity;
import com.red_escuela.backend.identity.entity.Student;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "course_enrollment_application")
public class CourseEnrollmentApplication {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @Column(name = "academic_offering_cycle_id")
    private Long academicOfferingCycleId;

    @Column(name = "section_overrides")
    private String sectionOverrides;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @Column(name = "payment_receipt_id")
    private Long paymentReceiptId;

    @Transient
    private String receiptStatus;

    @Transient
    private String receiptRejectionReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_enrollment_id")
    private CourseEnrollment courseEnrollment;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    public boolean cancelIfPending() {
        if (courseEnrollment != null || cancelledAt != null) {
            return false;
        }
        this.cancelledAt = ApplicationTime.now();
        return true;
    }
}
