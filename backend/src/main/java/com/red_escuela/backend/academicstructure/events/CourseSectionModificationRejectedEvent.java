package com.red_escuela.backend.academicstructure.events;

import com.red_escuela.backend.academicstructure.entity.CourseSectionModificationProposal;
import com.red_escuela.backend.shared.event.CorrelationIds;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.Instant;

public record CourseSectionModificationRejectedEvent(String correlationId, Instant occurredAt, Long proposalId, Long sectionId,
                                                    String courseName, String sectionName, Long requestedByPersonId, String rejectionReason) implements DomainEvent {

    public static CourseSectionModificationRejectedEvent rejectedFor(CourseSectionModificationProposal proposal) {
        var section = proposal.getCourseSection();
        return new CourseSectionModificationRejectedEvent(CorrelationIds.current(), ApplicationTime.instant(), proposal.getId(), section.getId(),
                section.getCourseSubject().getName(), section.getName(),
                proposal.getRequestedBy() == null ? null : proposal.getRequestedBy().getId(), proposal.getRejectionReason());
    }
}
