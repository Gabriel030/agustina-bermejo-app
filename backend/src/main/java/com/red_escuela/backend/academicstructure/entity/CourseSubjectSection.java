package com.red_escuela.backend.academicstructure.entity;

import java.util.Optional;
import java.time.LocalDate;
import org.springframework.modulith.NamedInterface;

import jakarta.persistence.*;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.persistence.PercentageConverter;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;
import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.shared.domain.StatusType;

@NamedInterface("model")
@Getter
@Setter
@Entity
@Table(name = "course_section")
public class CourseSubjectSection {
    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @Column(name = "name", nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_subject_id", nullable = false)
    private CourseSubject courseSubject;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "term_id", nullable = false)
    private Term term;

    @Column(name = "evaluation_scheme_id")
    private Long evaluationSchemeId;

    public Long effectiveEvaluationSchemeId() {
        return courseSubject != null && courseSubject.getEvaluationSchemeId() != null ? courseSubject.getEvaluationSchemeId() : evaluationSchemeId;
    }

    @Column(name = "grading_rule_set_id")
    private Long gradingRuleSetId;

    public Long effectiveGradingRuleSetId() {
        if (gradingRuleSetId != null) {
            return gradingRuleSetId;
        }
        return courseSubject == null ? null : courseSubject.getGradingRuleSetId();
    }

    @Column(name = "schedule")
    private String schedule;

    @Column(name = "capacity")
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private StatusType status;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Convert(converter = PercentageConverter.class)
    @Column(name = "max_absence_percentage", precision = 7, scale = 6)
    private Percentage maxAbsenceRate;

    @OneToMany(mappedBy = "section", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CourseSubjectSectionInstructor> instructors;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "academic_offering_cycle_id")
    private AcademicOfferingCycle academicOfferingCycle;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift")
    private SectionShift shift;

    @Column(name = "code", updatable = false)
    private String code;

    @Column(name = "description")
    private String description;

    @Column(name = "pending_approval", nullable = false)
    private boolean pendingApproval = false;

    public String getModuleName() {
        return courseSubject.getName();
    }

    public boolean isOpenForEnrollment() {
        return getStatus() == StatusType.ACTIVE && (academicOfferingCycle == null || academicOfferingCycle.isOpenForEnrollment());
    }

    public LocalDateTime periodStart() {
        return editionPeriod().map(CourseEditionPeriod::getStartDate).map(LocalDate::atStartOfDay)
                .orElseGet(term::getStartDate);
    }

    public LocalDateTime periodEnd() {
        return editionPeriod().map(CourseEditionPeriod::getEndDate).map(date -> date.atTime(23, 59, 59))
                .orElseGet(term::getEndDate);
    }

    public LocalDateTime registrationClosesAt() {
        return editionPeriod().map(CourseEditionPeriod::getRegistrationEnd).orElseGet(term::getEnrollmentEnd);
    }

    public boolean hasRegistrationEndedAt(LocalDateTime moment) {
        return editionPeriod().map(CourseEditionPeriod::getRegistrationEnd)
                .map(closesAt -> closesAt.isBefore(moment))
                .orElseGet(() -> term.hasEnrollmentEndedAt(moment));
    }

    public boolean hasOwnPeriod() {
        return editionPeriod().map(period -> period.getStartDate() != null || period.getEndDate() != null).orElse(false);
    }

    private Optional<CourseEditionPeriod> editionPeriod() {
        return Optional.ofNullable(academicOfferingCycle).map(AcademicOfferingCycle::getCoursePeriod);
    }

    public boolean isOfferingApproved() {
        return academicOfferingCycle == null || academicOfferingCycle.wasApproved();
    }
}
