package com.red_escuela.backend.enrollment.entity;
import com.red_escuela.backend.identity.entity.Student;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

    @Column(name = "agreed_price_version_id")
    private Long agreedPriceVersionId;

    @Column(name = "section_overrides")
    private String sectionOverrides;

    @Column(name = "invoice_id")
    private Long invoiceId;

    @ElementCollection
    @CollectionTable(name = "course_enrollment_application_invoice", joinColumns = @JoinColumn(name = "application_id"))
    @Column(name = "invoice_id", nullable = false)
    private Set<Long> admissionInvoiceIds = new LinkedHashSet<>();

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

    public List<Long> coveredInvoiceIds() {
        Set<Long> covered = new LinkedHashSet<>(admissionInvoiceIds);
        if (invoiceId != null) {
            covered.add(invoiceId);
        }
        return covered.stream().sorted().toList();
    }

    public boolean cancelIfPending() {
        if (courseEnrollment != null || cancelledAt != null) {
            return false;
        }
        this.cancelledAt = ApplicationTime.now();
        return true;
    }
}
