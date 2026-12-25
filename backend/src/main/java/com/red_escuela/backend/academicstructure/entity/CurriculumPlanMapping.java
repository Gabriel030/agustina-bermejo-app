package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanMappingNotEditableException;
import com.red_escuela.backend.academicstructure.domain.PlanMappingNotSegregatedException;
import com.red_escuela.backend.academicstructure.domain.PlanMappingNotSubmittedException;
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

    @Column(name = "submitted_by_id")
    private Long submittedById;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "returned_by_id")
    private Long returnedById;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "returned_notes")
    private String returnedNotes;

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

    public boolean isSubmitted() {
        return status == PlanMappingStatus.SUBMITTED;
    }

    public boolean isOpenDraft() {
        return isDraft() || isSubmitted();
    }

    public void replaceRows(List<PlanMappingRow> rows) {
        requireDraft();
        items.clear();
        addRows(rows);
    }

    public void submit(Long submitterId, LocalDateTime now) {
        requireDraft();
        status = PlanMappingStatus.SUBMITTED;
        submittedById = submitterId;
        submittedAt = now;
        returnedById = null;
        returnedAt = null;
        returnedNotes = null;
    }

    public void returnToDraft(Long returnerId, LocalDateTime now, String notes) {
        requireSubmitted();
        status = PlanMappingStatus.DRAFT;
        submittedById = null;
        submittedAt = null;
        returnedById = returnerId;
        returnedAt = now;
        returnedNotes = notes;
    }

    public void publish(Long publisherId, LocalDateTime now, String validation) {
        requirePublishableBy(publisherId);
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

    public void requirePublishableBy(Long publisherId) {
        requireSubmitted();
        if (publisherId.equals(submittedById)) {
            throw new PlanMappingNotSegregatedException(id);
        }
    }

    public void requireSubmitted() {
        if (!isSubmitted()) {
            throw new PlanMappingNotSubmittedException(id);
        }
    }

    public void requireDraft() {
        if (!isDraft()) {
            throw new CurriculumPlanMappingNotEditableException(id);
        }
    }
}
