package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "section_grade_item_submission_audit")
public class SectionGradeItemSubmissionAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "section_kind", nullable = false)
    private SectionKind sectionKind;

    @Column(name = "section_id", nullable = false)
    private Long sectionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "grade_item_type", nullable = false)
    private GradeItemType gradeItemType;

    @Column(name = "sequence_number", nullable = false)
    private int sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false)
    private GradeItemSubmissionAction action;

    @Column(name = "actor_person_id")
    private Long actorPersonId;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;

    @Column(name = "reason", length = 500)
    private String reason;

    public static SectionGradeItemSubmissionAudit of(
            SectionKind sectionKind, Long sectionId, GradeItemType gradeItemType, int sequenceNumber,
            GradeItemSubmissionAction action, Long actorPersonId, LocalDateTime occurredAt, String reason) {
        SectionGradeItemSubmissionAudit audit = new SectionGradeItemSubmissionAudit();
        audit.sectionKind = sectionKind;
        audit.sectionId = sectionId;
        audit.gradeItemType = gradeItemType;
        audit.sequenceNumber = sequenceNumber;
        audit.action = action;
        audit.actorPersonId = actorPersonId;
        audit.occurredAt = occurredAt;
        audit.reason = reason;
        return audit;
    }
}
