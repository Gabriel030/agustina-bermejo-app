package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.identity.entity.Person;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Entity
@NoArgsConstructor
@Table(name = "course_section_modification_proposal")
public class CourseSectionModificationProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "course_section_id", nullable = false)
    private CourseSubjectSection courseSection;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SectionModificationStatus status;

    @Column(name = "replaces_schedule", nullable = false)
    private boolean replacesSchedule;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requested_by_person_id")
    private Person requestedBy;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "course_section_modification_proposal_slot", joinColumns = @JoinColumn(name = "proposal_id"))
    private List<ProposedSlot> slots = new ArrayList<>();

    public static CourseSectionModificationProposal pending(
            CourseSubjectSection section, boolean replacesSchedule, List<ProposedSlot> slots, Person requestedBy, LocalDateTime requestedAt) {
        var proposal = new CourseSectionModificationProposal();
        proposal.courseSection = section;
        proposal.status = SectionModificationStatus.PENDING;
        proposal.replacesSchedule = replacesSchedule;
        proposal.requestedBy = requestedBy;
        proposal.requestedAt = requestedAt;
        proposal.slots = new ArrayList<>(slots);
        return proposal;
    }

    public void approve(LocalDateTime resolvedAt) {
        ensurePending();
        this.status = SectionModificationStatus.APPROVED;
        this.resolvedAt = resolvedAt;
    }

    public void reject(String reason, LocalDateTime resolvedAt) {
        ensurePending();
        this.status = SectionModificationStatus.REJECTED;
        this.rejectionReason = reason;
        this.resolvedAt = resolvedAt;
    }

    public boolean isPending() {
        return status == SectionModificationStatus.PENDING;
    }

    private void ensurePending() {
        if (!isPending()) {
            throw new IllegalStateException("Course section modification proposal is not pending: " + id);
        }
    }
}
