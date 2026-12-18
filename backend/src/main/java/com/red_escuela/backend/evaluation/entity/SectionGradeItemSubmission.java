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
@Table(name = "section_grade_item_submission")
public class SectionGradeItemSubmission {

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
    @Column(name = "status", nullable = false)
    private GradeItemSubmissionStatus status;

    @Column(name = "submitted_by_id")
    private Long submittedById;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    @Column(name = "returned_by_id")
    private Long returnedById;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(name = "return_reason", length = 500)
    private String returnReason;

    public static SectionGradeItemSubmission pending(
            SectionKind sectionKind, Long sectionId, GradeItemType gradeItemType, int sequenceNumber,
            LocalDateTime submittedAt, Long submittedById) {
        SectionGradeItemSubmission submission = new SectionGradeItemSubmission();
        submission.sectionKind = sectionKind;
        submission.sectionId = sectionId;
        submission.gradeItemType = gradeItemType;
        submission.sequenceNumber = sequenceNumber;
        submission.status = GradeItemSubmissionStatus.PENDING_AUTHORIZATION;
        submission.submittedAt = submittedAt;
        submission.submittedById = submittedById;
        return submission;
    }

    public boolean isPending() {
        return status == GradeItemSubmissionStatus.PENDING_AUTHORIZATION;
    }

    public void resubmit(LocalDateTime at, Long personId) {
        status = GradeItemSubmissionStatus.PENDING_AUTHORIZATION;
        submittedAt = at;
        submittedById = personId;
        returnedAt = null;
        returnedById = null;
        returnReason = null;
    }

    public void returnToDraft(LocalDateTime at, Long personId, String reason) {
        status = GradeItemSubmissionStatus.RETURNED;
        returnedAt = at;
        returnedById = personId;
        returnReason = reason;
    }
}
