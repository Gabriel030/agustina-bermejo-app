package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingNotEditableException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "curriculum_plan_mapping")
public class CurriculumPlanMapping {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "from_plan_id", nullable = false, updatable = false)
    private Long fromPlanId;

    @Column(name = "to_plan_id", nullable = false, updatable = false)
    private Long toPlanId;

    @Column(name = "version", nullable = false, updatable = false)
    private Integer version;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PlanMappingStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "published_by_id")
    private Long publishedById;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "validation_snapshot")
    private String validationSnapshot;

    @OneToMany(mappedBy = "mapping", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<CurriculumPlanMappingItem> items = new ArrayList<>();

    public static CurriculumPlanMapping draft(Long fromPlanId, Long toPlanId, int version, List<PlanMappingRow> rows,
                                              LocalDateTime now) {
        CurriculumPlanMapping mapping = new CurriculumPlanMapping();
        mapping.fromPlanId = fromPlanId;
        mapping.toPlanId = toPlanId;
        mapping.version = version;
        mapping.status = PlanMappingStatus.DRAFT;
        mapping.createdAt = now;
        mapping.addRows(rows);
        return mapping;
    }

    public List<PlanMappingRow> rows() {
        return items.stream().map(CurriculumPlanMappingItem::toRow).toList();
    }

    public boolean isPublished() {
        return status == PlanMappingStatus.PUBLISHED;
    }

    public boolean isDraft() {
        return status == PlanMappingStatus.DRAFT;
    }

    public void replaceRows(List<PlanMappingRow> rows) {
        requireDraft();
        items.clear();
        addRows(rows);
    }

    public void publish(Long publisherId, LocalDateTime now, String validation) {
        requireDraft();
        status = PlanMappingStatus.PUBLISHED;
        publishedById = publisherId;
        publishedAt = now;
        validationSnapshot = validation;
    }

    public void supersede() {
        if (status == PlanMappingStatus.PUBLISHED) {
            status = PlanMappingStatus.SUPERSEDED;
        }
    }

    public String snapshot() {
        return "v" + version + "|" + status + "|plan " + fromPlanId + " -> plan " + toPlanId + "|" + items.size() + " filas";
    }

    private void addRows(List<PlanMappingRow> rows) {
        rows.stream().map(row -> CurriculumPlanMappingItem.of(this, row)).forEach(items::add);
    }

    private void requireDraft() {
        if (!isDraft()) {
            throw new CurriculumPlanMappingNotEditableException(id);
        }
    }
}
