package com.red_escuela.backend.enrollment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "prospect_follow_up")
@NoArgsConstructor
@Getter
public class ProspectFollowUp {

    @Id
    @Column(name = "student_id")
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "stage", nullable = false, length = 30)
    private ProspectStage stage;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", length = 30)
    private ProspectSource source;

    @Enumerated(EnumType.STRING)
    @Column(name = "loss_reason", length = 30)
    private ProspectLossReason lossReason;

    @Column(name = "assigned_person_id")
    private Long assignedPersonId;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static ProspectFollowUp open(Long studentId, ProspectSource source, LocalDateTime now) {
        ProspectFollowUp followUp = new ProspectFollowUp();
        followUp.studentId = studentId;
        followUp.stage = ProspectStage.NEW;
        followUp.source = source;
        followUp.createdAt = now;
        followUp.updatedAt = now;
        return followUp;
    }

    public static ProspectFollowUp openForConfirmedStudent(Long studentId, ProspectSource source, LocalDateTime now) {
        ProspectFollowUp followUp = open(studentId, source, now);
        followUp.stage = ProspectStage.ENROLLED;
        return followUp;
    }

    public boolean hasVersion(Long expectedVersion) {
        return version.equals(expectedVersion);
    }

    public boolean differsFrom(ProspectStage stage, ProspectSource source, Long assignedPersonId,
                               ProspectLossReason lossReason) {
        return this.stage != stage || this.source != source || !Objects.equals(this.assignedPersonId, assignedPersonId)
                || this.lossReason != lossReason;
    }

    public void update(ProspectStage stage, ProspectSource source, Long assignedPersonId, ProspectLossReason lossReason,
                       LocalDateTime now) {
        this.stage = stage;
        this.source = source;
        this.assignedPersonId = assignedPersonId;
        this.lossReason = stage == ProspectStage.LOST ? lossReason : null;
        this.updatedAt = now;
    }

    public void moveTo(ProspectStage stage, LocalDateTime now) {
        update(stage, source, assignedPersonId, null, now);
    }

    public boolean isIn(ProspectStage stage) {
        return this.stage == stage;
    }

    public String auditSnapshot() {
        String snapshot = "stage=" + stage + ",source=" + source + ",assignedPersonId=" + assignedPersonId;
        return lossReason == null ? snapshot : snapshot + ",lossReason=" + lossReason;
    }
}
