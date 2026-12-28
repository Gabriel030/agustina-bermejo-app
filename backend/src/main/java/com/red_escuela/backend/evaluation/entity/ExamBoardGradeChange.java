package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.shared.domain.Grade;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "exam_board_grade_change")
public class ExamBoardGradeChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_board_id", nullable = false)
    private Long examBoardId;

    @Column(name = "registration_id", nullable = false)
    private Long registrationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "field", nullable = false)
    private ExamBoardGradeField field;

    @Column(name = "previous_score")
    private Grade previousScore;

    @Column(name = "new_score")
    private Grade newScore;

    @Column(name = "reason", length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ExamBoardGradeChangeStatus status;

    @Column(name = "actor_person_id", nullable = false)
    private Long actorPersonId;

    @Column(name = "instructor_id")
    private Long instructorId;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    @Column(name = "resolved_by_person_id")
    private Long resolvedByPersonId;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "resolution_reason", length = 500)
    private String resolutionReason;

    public static ExamBoardGradeChange applied(Long examBoardId, Long registrationId, ExamBoardGradeField field,
                                               Grade previousScore, Grade newScore, String reason, Long actorPersonId,
                                               Long instructorId, LocalDateTime changedAt) {
        return of(examBoardId, registrationId, field, previousScore, newScore, reason, actorPersonId, instructorId,
                changedAt, ExamBoardGradeChangeStatus.APPLIED);
    }

    public static ExamBoardGradeChange pending(Long examBoardId, Long registrationId, ExamBoardGradeField field,
                                               Grade previousScore, Grade newScore, String reason, Long actorPersonId,
                                               Long instructorId, LocalDateTime changedAt) {
        return of(examBoardId, registrationId, field, previousScore, newScore, reason, actorPersonId, instructorId,
                changedAt, ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION);
    }

    private static ExamBoardGradeChange of(Long examBoardId, Long registrationId, ExamBoardGradeField field,
                                           Grade previousScore, Grade newScore, String reason, Long actorPersonId,
                                           Long instructorId, LocalDateTime changedAt, ExamBoardGradeChangeStatus status) {
        ExamBoardGradeChange change = new ExamBoardGradeChange();
        change.examBoardId = examBoardId;
        change.registrationId = registrationId;
        change.field = field;
        change.previousScore = previousScore;
        change.newScore = newScore;
        change.reason = reason;
        change.actorPersonId = actorPersonId;
        change.instructorId = instructorId;
        change.changedAt = changedAt;
        change.status = status;
        return change;
    }

    public boolean isPending() {
        return status == ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION;
    }

    public void authorize(Long resolverPersonId, LocalDateTime at) {
        resolve(ExamBoardGradeChangeStatus.APPLIED, resolverPersonId, at, null);
    }

    public void reject(Long resolverPersonId, LocalDateTime at, String rejectionReason) {
        resolve(ExamBoardGradeChangeStatus.REJECTED, resolverPersonId, at, rejectionReason);
    }

    private void resolve(ExamBoardGradeChangeStatus resolution, Long resolverPersonId, LocalDateTime at, String rejectionReason) {
        status = resolution;
        resolvedByPersonId = resolverPersonId;
        resolvedAt = at;
        resolutionReason = rejectionReason;
    }
}
