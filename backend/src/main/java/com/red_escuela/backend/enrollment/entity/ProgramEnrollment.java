package com.red_escuela.backend.enrollment.entity;

import org.springframework.modulith.NamedInterface;
import com.red_escuela.backend.identity.entity.Student;
import jakarta.persistence.*;
import com.red_escuela.backend.enrollment.events.ProgramEnrollmentGraduatedEvent;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.data.domain.AfterDomainEventPublication;
import org.springframework.data.domain.DomainEvents;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.enrollment.exception.ProgramEnrollmentRequiredException;

@NamedInterface("model")
@Getter
@Setter
@Entity
@Table(name = "program_enrollment")
public class ProgramEnrollment implements BillableEnrollment {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id", nullable = false)
    private Program program;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private CurriculumPlan plan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_cohort_id")
    private ProgramCohort programCohort;

    @Column(name = "current_billing_template_id")
    private Long currentBillingTemplateId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "admission_application_id")
    private ProgramEnrollmentApplication admissionApplication;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private ProgramEnrollmentStatus status;

    @Column(name = "enrollment_date")
    private LocalDateTime enrollmentDate;

    @Column(name = "completion_date")
    private LocalDateTime completionDate;

    @OneToMany(mappedBy = "programEnrollment", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = false)
    private List<SubjectSectionEnrollment> sectionEnrollments;

    public boolean isActive() {
        return status == ProgramEnrollmentStatus.ENROLLED || status == ProgramEnrollmentStatus.PAUSED;
    }

    public void requireActive() {
        if (!isActive()) {
            throw new ProgramEnrollmentRequiredException(id);
        }
    }

    public void complete(LocalDateTime completedAt) {
        requireActive();
        status = ProgramEnrollmentStatus.COMPLETED;
        completionDate = completedAt;
        pendingGraduationEvent = ProgramEnrollmentGraduatedEvent.graduatedOn(student.getId(), id, completedAt.toLocalDate());
    }

    @Column(name = "withdrawal_effective_date")
    private LocalDate withdrawalEffectiveDate;

    @Column(name = "withdrawal_registered_on")
    private LocalDate withdrawalRegisteredOn;

    @Column(name = "entry_year")
    private Integer entryYear;

    @Column(name = "expected_graduation_on")
    private LocalDate expectedGraduationOn;

    @Column(name = "withdrawn_by_person_id")
    private Long withdrawnByPersonId;

    @Column(name = "withdrawal_reason")
    private String withdrawalReason;

    @Transient
    private ProgramEnrollmentGraduatedEvent pendingGraduationEvent;

    public void markWithdrawn(LocalDate effectiveDate, LocalDateTime completionMoment, LocalDate registeredOn, Long registeredByPersonId) {
        this.status = ProgramEnrollmentStatus.WITHDRAWN;
        this.withdrawalEffectiveDate = effectiveDate;
        this.withdrawalRegisteredOn = registeredOn;
        this.completionDate = completionMoment;
        this.withdrawnByPersonId = registeredByPersonId;
    }

    @DomainEvents
    List<Object> publishGraduationEvents() {
        return pendingGraduationEvent == null ? List.of() : List.of(pendingGraduationEvent);
    }

    @AfterDomainEventPublication
    void clearGraduationEvents() {
        pendingGraduationEvent = null;
    }
    public void setProgramCohort(ProgramCohort cohort) {
        this.programCohort = cohort;
        this.expectedGraduationOn = cohort == null ? null : cohort.getExpectedGraduationOn();
    }
}
