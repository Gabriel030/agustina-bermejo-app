package com.red_escuela.backend.academicstructure.entity;

import org.springframework.modulith.NamedInterface;

import com.red_escuela.backend.academicstructure.exception.IncompleteSubjectException;
import com.red_escuela.backend.academicstructure.exception.SubjectInvalidTransitionException;
import com.red_escuela.backend.academicstructure.exception.SubjectNotAssignableToPlanException;
import com.red_escuela.backend.academicstructure.exception.SubjectNotOpenableForSectionsException;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NamedInterface("model")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "subject")
public class Subject {
    public static final int DEFAULT_MAX_FINAL_EXAM_ATTEMPTS = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true)
    private String name;

    @Column(name = "code", nullable = false, unique = true, length = 4)
    private String code;

    @Column(name = "description")
    private String description;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SubjectStatus status = SubjectStatus.DRAFT;

    @Builder.Default
    @Column(name = "max_final_exam_attempts", nullable = false)
    private Integer maxFinalExamAttempts = DEFAULT_MAX_FINAL_EXAM_ATTEMPTS;

    @Column(name = "weekly_hours")
    private Integer weeklyHours;

    @Column(name = "weekly_hours_lab")
    private Integer weeklyHoursLab;

    @Enumerated(EnumType.STRING)
    @Column(name = "grade_mode")
    private GradeMode gradeMode;

    @Column(name = "rejection_reason", length = 500)
    private String rejectionReason;

    @Column(name = "evaluation_scheme_id")
    private Long evaluationSchemeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "syllabus_id")
    private Syllabus syllabus;

    public Long getSyllabusId() {
        return syllabus == null ? null : syllabus.getId();
    }
    @Column(name = "grading_rule_set_id")
    private Long gradingRuleSetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "period_type")
    private SubjectPeriodType periodType;

    public void requireEditable() {
        if (status == SubjectStatus.PENDING_APPROVAL) {
            throw new SubjectInvalidTransitionException(id, status, "editar");
        }
    }

    public void changeCode(String newCode) {
        if (newCode.equals(code)) {
            return;
        }
        if (status != SubjectStatus.DRAFT && status != SubjectStatus.REJECTED) {
            throw new SubjectInvalidTransitionException(id, status, "cambiar el código de");
        }
        code = newCode;
    }

    public void submitForApproval() {
        if (status != SubjectStatus.DRAFT && status != SubjectStatus.REJECTED) {
            throw new SubjectInvalidTransitionException(id, status, "enviar a aprobación");
        }
        if (!hasWeeklyHours()) {
            throw new IncompleteSubjectException(id, "al menos un tipo de horas semanales es obligatorio");
        }
        if (gradeMode == null) {
            throw new IncompleteSubjectException(id, "la modalidad de calificación es obligatoria");
        }
        status = SubjectStatus.PENDING_APPROVAL;
        rejectionReason = null;
    }

    public void approve() {
        requirePendingApproval("aprobar");
        status = SubjectStatus.ACTIVE;
    }

    public void reject(String reason) {
        requirePendingApproval("rechazar");
        status = SubjectStatus.REJECTED;
        rejectionReason = reason;
    }

    public void deactivate() {
        if (status != SubjectStatus.ACTIVE) {
            throw new SubjectInvalidTransitionException(id, status, "desactivar");
        }
        status = SubjectStatus.INACTIVE;
    }

    public void reactivate() {
        if (status != SubjectStatus.INACTIVE) {
            throw new SubjectInvalidTransitionException(id, status, "reactivar");
        }
        status = SubjectStatus.ACTIVE;
    }

    public void requireAssignableToPlan() {
        if (status == SubjectStatus.DRAFT || status == SubjectStatus.PENDING_APPROVAL || status == SubjectStatus.REJECTED) {
            throw new SubjectNotAssignableToPlanException(id, status);
        }
    }

    public void requireOpenableForSections() {
        if (status != SubjectStatus.ACTIVE) {
            throw new SubjectNotOpenableForSectionsException(id, status);
        }
    }

    private boolean hasWeeklyHours() {
        return positive(weeklyHours) || positive(weeklyHoursLab);
    }

    private static boolean positive(Integer value) {
        return value != null && value > 0;
    }

    private void requirePendingApproval(String action) {
        if (status != SubjectStatus.PENDING_APPROVAL) {
            throw new SubjectInvalidTransitionException(id, status, action);
        }
    }

    public void setMaxFinalExamAttempts(Integer maxFinalExamAttempts) {
        this.maxFinalExamAttempts = maxFinalExamAttempts == null ? DEFAULT_MAX_FINAL_EXAM_ATTEMPTS : maxFinalExamAttempts;
    }

    public boolean isCriticalFieldsChangeBlocked(boolean hasPreviousSections, GradeMode newGradeMode,
                                                 Integer newMaxFinalExamAttempts, Integer newWeeklyHours,
                                                 Integer newWeeklyHoursLab) {
        return status == SubjectStatus.ACTIVE && hasPreviousSections
                && (differs(newGradeMode, gradeMode) || differs(newMaxFinalExamAttempts, maxFinalExamAttempts)
                || differs(newWeeklyHours, weeklyHours) || differs(newWeeklyHoursLab, weeklyHoursLab));
    }

    private static <T> boolean differs(T requested, T current) {
        return requested != null && !requested.equals(current);
    }

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "enrollment_debt_mode", nullable = false, length = 10)
    private com.red_escuela.backend.shared.module.DebtBlockMode enrollmentDebtMode = com.red_escuela.backend.shared.module.DebtBlockMode.GENERAL;

    @Column(name = "enrollment_debt_cap")
    private Integer enrollmentDebtCap;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "final_debt_mode", nullable = false, length = 10)
    private com.red_escuela.backend.shared.module.DebtBlockMode finalDebtMode = com.red_escuela.backend.shared.module.DebtBlockMode.GENERAL;

    @Column(name = "final_debt_cap")
    private Integer finalDebtCap;

    public com.red_escuela.backend.shared.module.DebtBlockOverride enrollmentDebtBlock() {
        return new com.red_escuela.backend.shared.module.DebtBlockOverride(enrollmentDebtMode, enrollmentDebtCap);
    }

    public com.red_escuela.backend.shared.module.DebtBlockOverride finalDebtBlock() {
        return new com.red_escuela.backend.shared.module.DebtBlockOverride(finalDebtMode, finalDebtCap);
    }

    public void changeEnrollmentDebtBlock(com.red_escuela.backend.shared.module.DebtBlockOverride override) {
        enrollmentDebtMode = override.mode();
        enrollmentDebtCap = override.cap();
    }

    public void changeFinalDebtBlock(com.red_escuela.backend.shared.module.DebtBlockOverride override) {
        finalDebtMode = override.mode();
        finalDebtCap = override.cap();
    }

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "grade_publication_circuit", nullable = false)
    private GradePublicationCircuit gradePublicationCircuit = GradePublicationCircuit.DIRECT;

    @Column(name = "regularity_validity_years")
    private Integer regularityValidityYears;

    @Builder.Default
    @Column(name = "late_exam_allowed", nullable = false)
    private boolean lateExamAllowed = true;

    @Builder.Default
    @Column(name = "excluded_from_graduation", nullable = false)
    private boolean excludedFromGraduation = false;

    @Builder.Default
    @Column(name = "excluded_from_average", nullable = false)
    private boolean excludedFromAverage = false;

    @Builder.Default
    @Column(name = "free_exam_allowed", nullable = false)
    private boolean freeExamAllowed = false;

    public void changeRegularityValidityYears(Integer years) {
        regularityValidityYears = years == null || years <= 0 ? null : years;
    }

    public boolean isRegularityExpired(LocalDate regularizedOn, LocalDate today) {
        return regularityValidityYears != null && regularizedOn != null
                && today.isAfter(regularizedOn.plusYears(regularityValidityYears));
    }
}
