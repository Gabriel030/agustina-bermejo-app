package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingKind;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingMergeRule;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "curriculum_plan_mapping_item")
public class CurriculumPlanMappingItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mapping_id", nullable = false, updatable = false)
    private CurriculumPlanMapping mapping;

    @Column(name = "from_subject_id")
    private Long fromSubjectId;

    @Column(name = "to_subject_id")
    private Long toSubjectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    private PlanMappingKind kind;

    @Column(name = "proposed", nullable = false)
    private boolean proposed;

    @Column(name = "approval_transfer")
    private Boolean approvalTransfer;

    @Column(name = "carry_regularity", nullable = false)
    private boolean carryRegularity;

    @Enumerated(EnumType.STRING)
    @Column(name = "merge_rule")
    private PlanMappingMergeRule mergeRule;

    @Column(name = "notes", length = 500)
    private String notes;

    static CurriculumPlanMappingItem of(CurriculumPlanMapping mapping, PlanMappingRow row) {
        CurriculumPlanMappingItem item = new CurriculumPlanMappingItem();
        item.mapping = mapping;
        item.fromSubjectId = row.fromSubjectId();
        item.toSubjectId = row.toSubjectId();
        item.kind = row.kind();
        item.proposed = row.proposed();
        item.approvalTransfer = row.approvalTransfer();
        item.carryRegularity = row.carryRegularity();
        item.mergeRule = row.mergeRule();
        item.notes = row.notes();
        return item;
    }

    PlanMappingRow toRow() {
        return new PlanMappingRow(fromSubjectId, toSubjectId, kind, proposed, approvalTransfer, carryRegularity, mergeRule, notes);
    }
}
