package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteHistoryAction;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteRelationKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "program_subject_prerequisite_history")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class PrerequisiteHistoryEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id", nullable = false, updatable = false)
    private Long planId;

    @Column(name = "program_subject_id", nullable = false, updatable = false)
    private Long programSubjectId;

    @Column(name = "prerequisite_program_subject_id", nullable = false, updatable = false)
    private Long prerequisiteProgramSubjectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "relation_kind", nullable = false, updatable = false)
    private PrerequisiteRelationKind relationKind;

    @Enumerated(EnumType.STRING)
    @Column(name = "requirement_type", updatable = false)
    private RequirementType requirementType;

    @Enumerated(EnumType.STRING)
    @Column(name = "exam_requirement_type", updatable = false)
    private RequirementType examRequirementType;

    @Enumerated(EnumType.STRING)
    @Column(name = "promotion_requirement_type", updatable = false)
    private RequirementType promotionRequirementType;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, updatable = false)
    private PrerequisiteHistoryAction action;

    @Column(name = "target_subject_name", nullable = false, updatable = false)
    private String targetSubjectName;

    @Column(name = "prerequisite_subject_name", nullable = false, updatable = false)
    private String prerequisiteSubjectName;

    @Column(name = "actor_person_id", updatable = false)
    private Long actorPersonId;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private LocalDateTime occurredAt;
}
