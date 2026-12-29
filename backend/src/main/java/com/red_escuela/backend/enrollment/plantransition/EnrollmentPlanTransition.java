package com.red_escuela.backend.enrollment.plantransition;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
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
@Table(name = "enrollment_plan_transition")
public class EnrollmentPlanTransition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "program_enrollment_id", nullable = false, updatable = false)
    private Long programEnrollmentId;

    @Column(name = "from_plan_id", updatable = false)
    private Long fromPlanId;

    @Column(name = "to_plan_id", nullable = false, updatable = false)
    private Long toPlanId;

    @Column(name = "mapping_id", updatable = false)
    private Long mappingId;

    @Column(name = "batch_id", updatable = false)
    private Long batchId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false)
    private PlanTransitionKind kind;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private EnrollmentPlanTransitionStatus status;

    @Column(name = "reason")
    private String reason;

    @Column(name = "actor_person_id", updatable = false)
    private Long actorPersonId;

    @Column(name = "happened_at", nullable = false, updatable = false)
    private LocalDateTime happenedAt;

    @ElementCollection
    @CollectionTable(name = "enrollment_plan_transition_item", joinColumns = @JoinColumn(name = "transition_id"))
    private List<EnrollmentPlanTransitionItem> items = new ArrayList<>();

    public static EnrollmentPlanTransition appliedByBatch(Long programEnrollmentId, PlanTransitionBatch batch,
                                                          String reason, Long actorPersonId, LocalDateTime now,
                                                          List<EnrollmentPlanTransitionItem> items) {
        EnrollmentPlanTransition transition = new EnrollmentPlanTransition();
        transition.programEnrollmentId = programEnrollmentId;
        transition.fromPlanId = batch.getFromPlanId();
        transition.toPlanId = batch.getToPlanId();
        transition.mappingId = batch.getMappingId();
        transition.batchId = batch.getId();
        transition.kind = PlanTransitionKind.BATCH;
        transition.status = EnrollmentPlanTransitionStatus.APPLIED;
        transition.reason = reason;
        transition.actorPersonId = actorPersonId;
        transition.happenedAt = now;
        transition.items.addAll(items);
        return transition;
    }
}
