package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.ProgramDuration;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.shared.time.ApplicationTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.modulith.NamedInterface;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.red_escuela.backend.identity.entity.Person;

@NamedInterface("model")
@Getter
@Setter
@Entity
@Table(name = "program_cohort", uniqueConstraints = @UniqueConstraint(columnNames = {"template_id", "intake"}))
public class ProgramCohort {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "program_id", nullable = false)
    private Long programId;

    @Column(name = "term_id", nullable = false)
    private Long termId;

    @Column(name = "template_id")
    private Long templateId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "plan_id", nullable = false)
    private CurriculumPlan plan;

    @Enumerated(EnumType.STRING)
    @Column(name = "intake", nullable = false)
    private CohortIntake intake;

    @Column(name = "code", nullable = false, length = 20, updatable = false)
    private String code;

    @Column(name = "admission_start", nullable = false)
    private LocalDate admissionStart;

    @Column(name = "admission_end", nullable = false)
    private LocalDate admissionEnd;

    @Column(name = "cursada_start", nullable = false)
    private LocalDate cursadaStart;

    @Column(name = "expected_graduation_on")
    private LocalDate expectedGraduationOn;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private Person createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "opened_at")
    private LocalDateTime openedAt;

    @Column(name = "deactivated_at")
    private LocalDateTime deactivatedAt;

    public void scheduleExpectedGraduation() {
        this.expectedGraduationOn = ProgramDuration.expectedGraduationOn(cursadaStart, plan.durationInMonths())
                .orElse(null);
    }

    public boolean isOpen() {
        return openedAt != null;
    }

    public void markOpened(LocalDateTime when) {
        this.openedAt = when;
    }

    public boolean isDeactivated() {
        return deactivatedAt != null;
    }

    public void markDeactivated(LocalDateTime when) {
        this.deactivatedAt = when;
    }

    public void markReactivated() {
        this.deactivatedAt = null;
    }

    public boolean isAdmissionOpenOn(LocalDate day) {
        return isOpen() && !isDeactivated() && !day.isBefore(admissionStart) && !day.isAfter(admissionEnd);
    }

    @PrePersist
    void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = ApplicationTime.now();
        }
        if (this.code == null && this.intake != null && this.cursadaStart != null) {
            this.code = baseCode(this.cursadaStart.getYear(), this.intake);
        }
    }

    public static String baseCode(int year, CohortIntake intake) {
        return year + "-" + (intake == CohortIntake.FIRST ? 1 : 2) + "C";
    }
}
