package com.red_escuela.backend.enrollment.plantransition;

import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotApprovedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotEditableException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotPreviewedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionBatchNotSubmittedException;
import com.red_escuela.backend.enrollment.exception.PlanTransitionNotSegregatedException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "plan_transition_batch")
public class PlanTransitionBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "from_plan_id", nullable = false, updatable = false)
    private Long fromPlanId;

    @Column(name = "to_plan_id", nullable = false, updatable = false)
    private Long toPlanId;

    @Column(name = "mapping_id", nullable = false)
    private Long mappingId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private PlanTransitionBatchStatus status;

    @Column(name = "created_by_id", nullable = false, updatable = false)
    private Long createdById;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "previewed_at")
    private LocalDateTime previewedAt;

    @Column(name = "submitted_by_id")
    private Long submittedById;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "approved_by_id")
    private Long approvedById;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "returned_by_id")
    private Long returnedById;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "returned_notes")
    private String returnedNotes;

    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @Column(name = "notes")
    private String notes;

    public static PlanTransitionBatch draft(Long fromPlanId, Long toPlanId, Long mappingId, Long createdById,
                                            LocalDateTime now, String notes) {
        PlanTransitionBatch batch = new PlanTransitionBatch();
        batch.fromPlanId = fromPlanId;
        batch.toPlanId = toPlanId;
        batch.mappingId = mappingId;
        batch.status = PlanTransitionBatchStatus.DRAFT;
        batch.createdById = createdById;
        batch.createdAt = now;
        batch.notes = notes;
        return batch;
    }

    public void markPreviewed(LocalDateTime now) {
        if (status == PlanTransitionBatchStatus.DRAFT) {
            status = PlanTransitionBatchStatus.PREVIEWED;
        }
        previewedAt = now;
    }

    public void bindMapping(Long publishedMappingId) {
        mappingId = publishedMappingId;
    }

    public boolean acceptsPreview() {
        return status == PlanTransitionBatchStatus.DRAFT || status == PlanTransitionBatchStatus.PREVIEWED
                || status == PlanTransitionBatchStatus.IN_REVIEW;
    }

    public void requireDecidable() {
        requirePreviewed();
        if (status == PlanTransitionBatchStatus.APPLYING || status == PlanTransitionBatchStatus.APPLIED
                || status == PlanTransitionBatchStatus.CANCELLED) {
            throw new PlanTransitionBatchNotEditableException(id);
        }
    }

    public void reopenReview() {
        requireDecidable();
        status = PlanTransitionBatchStatus.IN_REVIEW;
        clearSignatures();
    }

    public void requireSubmittable() {
        requirePreviewed();
        if (status != PlanTransitionBatchStatus.PREVIEWED && status != PlanTransitionBatchStatus.IN_REVIEW) {
            throw new PlanTransitionBatchNotEditableException(id);
        }
    }

    public void submit(Long submitterId, LocalDateTime now) {
        requireSubmittable();
        status = PlanTransitionBatchStatus.SUBMITTED;
        submittedById = submitterId;
        submittedAt = now;
        returnedById = null;
        returnedAt = null;
        returnedNotes = null;
    }

    public void returnToReview(Long returnerId, LocalDateTime now, String observations) {
        requireSubmitted();
        status = PlanTransitionBatchStatus.IN_REVIEW;
        clearSignatures();
        returnedById = returnerId;
        returnedAt = now;
        returnedNotes = observations;
    }

    public void approve(Long approverId, LocalDateTime now) {
        requireSubmitted();
        if (approverId.equals(submittedById)) {
            throw new PlanTransitionNotSegregatedException(id);
        }
        status = PlanTransitionBatchStatus.APPROVED;
        approvedById = approverId;
        approvedAt = now;
    }

    public void requireAppliable() {
        if (status != PlanTransitionBatchStatus.APPROVED && status != PlanTransitionBatchStatus.APPLYING
                && status != PlanTransitionBatchStatus.APPLIED) {
            throw new PlanTransitionBatchNotApprovedException(id);
        }
    }

    public void startApplying() {
        if (status == PlanTransitionBatchStatus.APPROVED) {
            status = PlanTransitionBatchStatus.APPLYING;
        }
    }

    public void finishApplying(boolean needsReview, boolean awaitingCandidates, LocalDateTime now) {
        if (needsReview) {
            status = PlanTransitionBatchStatus.IN_REVIEW;
            clearSignatures();
        } else if (awaitingCandidates) {
            status = PlanTransitionBatchStatus.APPROVED;
        } else {
            status = PlanTransitionBatchStatus.APPLIED;
            closedAt = now;
        }
    }

    private void requirePreviewed() {
        if (status == PlanTransitionBatchStatus.DRAFT) {
            throw new PlanTransitionBatchNotPreviewedException(id);
        }
    }

    private void requireSubmitted() {
        if (status != PlanTransitionBatchStatus.SUBMITTED) {
            throw new PlanTransitionBatchNotSubmittedException(id);
        }
    }

    private void clearSignatures() {
        submittedById = null;
        submittedAt = null;
        approvedById = null;
        approvedAt = null;
    }

    public String snapshot() {
        return "{\"status\":\"" + status + "\",\"fromPlanId\":" + fromPlanId + ",\"toPlanId\":" + toPlanId
                + ",\"mappingId\":" + mappingId + "}";
    }
}
