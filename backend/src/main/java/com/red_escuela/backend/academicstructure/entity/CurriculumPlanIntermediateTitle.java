package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "curriculum_plan_intermediate_title")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CurriculumPlanIntermediateTitle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curriculum_plan_id", nullable = false, updatable = false)
    private CurriculumPlan plan;

    @Column(name = "name", nullable = false, length = 200)
    private String name;

    @Column(name = "valid_from", nullable = false)
    private LocalDate validFrom;

    @Column(name = "valid_to")
    private LocalDate validTo;

    @Column(name = "min_credits")
    private Integer minCredits;

    @Column(name = "resolution", length = 120)
    private String resolution;

    @Column(name = "active", nullable = false)
    private boolean active;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "curriculum_plan_intermediate_title_subject",
            joinColumns = @JoinColumn(name = "title_id"))
    @Column(name = "program_subject_id", nullable = false)
    private Set<Long> programSubjectIds = new LinkedHashSet<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static CurriculumPlanIntermediateTitle define(CurriculumPlan plan, String name, LocalDate validFrom,
                                                         LocalDate validTo, Integer minCredits,
                                                         String resolution, Set<Long> programSubjectIds, LocalDateTime now) {
        CurriculumPlanIntermediateTitle title = new CurriculumPlanIntermediateTitle();
        title.plan = plan;
        title.active = true;
        title.createdAt = now;
        title.redefine(name, validFrom, validTo, minCredits, resolution, programSubjectIds, now);
        return title;
    }

    public void redefine(String name, LocalDate validFrom, LocalDate validTo, Integer minCredits,
                         String resolution, Set<Long> programSubjectIds, LocalDateTime now) {
        this.name = name;
        this.validFrom = validFrom;
        this.validTo = validTo;
        this.minCredits = minCredits;
        this.resolution = resolution;
        this.programSubjectIds.clear();
        this.programSubjectIds.addAll(programSubjectIds);
        this.updatedAt = now;
    }

    public void deactivate(LocalDateTime now) {
        active = false;
        updatedAt = now;
    }
}
