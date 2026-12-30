package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import com.red_escuela.backend.academicstructure.domain.ProgramDuration;
import com.red_escuela.backend.academicstructure.domain.CreditsUsage;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotOpenForNewStudentsException;
import com.red_escuela.backend.academicstructure.domain.InvalidCurriculumPlanDatesException;
import com.red_escuela.backend.academicstructure.domain.InvalidCurriculumPlanTransitionException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.springframework.modulith.NamedInterface;

import java.time.LocalDate;

@NamedInterface("model")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "curriculum_plan")
public class CurriculumPlan {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "program_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Program program;

    @Column(name = "version_number", nullable = false)
    private Integer versionNumber;

    @Column(name = "name", nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CurriculumPlanStatus status;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_until")
    private LocalDate validUntil;

    @Column(name = "graduation_deadline")
    private LocalDate graduationDeadline;

    @Column(name = "total_years")
    private Integer totalYears;

    @Column(name = "total_months")
    private Integer totalMonths;

    @Builder.Default
    @Column(name = "uses_credits", nullable = false)
    private boolean usesCredits = true;

    @Builder.Default
    @Column(name = "total_credits_required", nullable = false)
    private Integer totalCreditsRequired = 0;

    @Column(name = "total_hours_required")
    private Integer totalHoursRequired;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolution_id")
    private AcademicResolution resolution;

    public static CurriculumPlan initialVersionOf(Program program, LocalDate validFrom) {
        return CurriculumPlan.builder()
                .program(program)
                .versionNumber(1)
                .name(program.getName() + " - Plan v1")
                .status(CurriculumPlanStatus.ACTIVE)
                .validFrom(validFrom)
                .totalYears(program.getTotalYears())
                .totalMonths(program.getTotalMonths())
                .usesCredits(program.isUsesCredits())
                .totalCreditsRequired(program.getTotalCreditsRequired())
                .totalHoursRequired(program.getTotalHoursRequired())
                .build();
    }

    public static CurriculumPlan draftVersionOf(Program program, int versionNumber, String name, LocalDate validFrom,
                                                Integer totalYears, Integer totalCreditsRequired, Integer totalHoursRequired) {
        return draftVersionOf(program, versionNumber, name, validFrom, totalYears, totalCreditsRequired,
                totalHoursRequired, program.isUsesCredits());
    }

    public static CurriculumPlan draftVersionOf(Program program, int versionNumber, String name, LocalDate validFrom,
                                                Integer totalYears, Integer totalCreditsRequired, Integer totalHoursRequired,
                                                boolean usesCredits) {
        return CurriculumPlan.builder()
                .program(program)
                .versionNumber(versionNumber)
                .name(name)
                .status(CurriculumPlanStatus.DRAFT)
                .validFrom(validFrom)
                .totalYears(totalYears)
                .totalMonths(ProgramDuration.monthsFor(totalYears, program.getTotalMonths()))
                .usesCredits(usesCredits)
                .totalCreditsRequired(CreditsUsage.creditsOf(usesCredits, totalCreditsRequired, "totalCreditsRequired"))
                .totalHoursRequired(totalHoursRequired)
                .build();
    }

    public CurriculumPlan assignResolution(AcademicResolution newResolution) {
        this.resolution = newResolution;
        return this;
    }

    public boolean isDraft() {
        return status == CurriculumPlanStatus.DRAFT;
    }

    public void requireActivatable() {
        if (status != CurriculumPlanStatus.DRAFT) {
            throw new InvalidCurriculumPlanTransitionException(id, status.name(), CurriculumPlanStatus.ACTIVE.name());
        }
    }

    public void activate() {
        requireActivatable();
        status = CurriculumPlanStatus.ACTIVE;
    }

    public void expire(LocalDate expiresOn, LocalDate graduationDeadline) {
        if (status != CurriculumPlanStatus.ACTIVE) {
            throw new InvalidCurriculumPlanTransitionException(id, status.name(), CurriculumPlanStatus.EXPIRED.name());
        }
        requireValidityRange(validFrom, expiresOn, graduationDeadline);
        status = CurriculumPlanStatus.EXPIRED;
        validUntil = expiresOn;
        this.graduationDeadline = graduationDeadline;
    }

    public void reschedule(LocalDate newValidFrom, LocalDate newGraduationDeadline) {
        LocalDate effectiveValidFrom = newValidFrom == null ? validFrom : newValidFrom;
        LocalDate effectiveDeadline = newGraduationDeadline == null ? graduationDeadline : newGraduationDeadline;
        requireValidityRange(effectiveValidFrom, validUntil, effectiveDeadline);
        validFrom = effectiveValidFrom;
        graduationDeadline = effectiveDeadline;
    }

    public void changeTotals(Integer newTotalYears, Integer newTotalCreditsRequired, Integer newTotalHoursRequired) {
        changeTotals(newTotalYears, newTotalCreditsRequired, newTotalHoursRequired, null);
    }

    public void changeTotals(Integer newTotalYears, Integer newTotalCreditsRequired, Integer newTotalHoursRequired,
                             Boolean newUsesCredits) {
        if (newTotalYears != null) {
            totalYears = newTotalYears;
        }
        if (newUsesCredits != null) {
            usesCredits = newUsesCredits;
        }
        if (newTotalCreditsRequired != null || !usesCredits) {
            totalCreditsRequired = CreditsUsage.creditsOf(usesCredits, newTotalCreditsRequired, "totalCreditsRequired");
        }
        if (newTotalHoursRequired != null) {
            totalHoursRequired = newTotalHoursRequired;
        }
    }

    public void mirrorTotalsOf(Program source) {
        totalYears = source.getTotalYears();
        totalMonths = source.getTotalMonths();
        usesCredits = source.isUsesCredits();
        totalCreditsRequired = source.getTotalCreditsRequired();
        totalHoursRequired = source.getTotalHoursRequired();
    }

    public boolean isNotExpiredBefore(LocalDate day) {
        return validUntil == null || !validUntil.isBefore(day);
    }

    public boolean isOpenForNewStudents(LocalDate today) {
        boolean notStartedYet = validFrom != null && today.isBefore(validFrom);
        boolean pastValidity = validUntil != null && today.isAfter(validUntil);
        boolean admitsAdmissions = status == CurriculumPlanStatus.ACTIVE || status == CurriculumPlanStatus.EXPIRED;
        return admitsAdmissions && !notStartedYet && !pastValidity;
    }

    public void requireOpenForNewStudents(LocalDate today) {
        if (!isOpenForNewStudents(today)) {
            throw new CurriculumPlanNotOpenForNewStudentsException(id);
        }
    }

    public boolean allowsExistingStudentsToContinue(LocalDate today) {
        if (status == CurriculumPlanStatus.DRAFT) {
            return false;
        }
        return graduationDeadline == null || !today.isAfter(graduationDeadline);
    }

    private static void requireValidityRange(LocalDate from, LocalDate until, LocalDate deadline) {
        if (until != null && from != null && until.isBefore(from)) {
            throw new InvalidCurriculumPlanDatesException("el vencimiento es anterior al inicio de vigencia");
        }
        if (deadline != null && until != null && deadline.isBefore(until)) {
            throw new InvalidCurriculumPlanDatesException("la fecha límite de egreso es anterior al vencimiento");
        }
    }

    public Integer durationInMonths() {
        return ProgramDuration.monthsFor(totalYears, totalMonths);
    }

    @PrePersist
    @PreUpdate
    void alignDurationWithYears() {
        totalMonths = durationInMonths();
    }

}
