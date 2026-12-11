package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.SectionModificationStatus;
import com.red_escuela.backend.academicstructure.events.CourseSectionModificationRejectedEvent;
import com.red_escuela.backend.academicstructure.exception.SectionModificationNotPendingException;
import com.red_escuela.backend.academicstructure.exception.SectionNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseSectionModificationProposalRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class CourseSectionModificationRejecter {

    private final CourseSubjectSectionRepository sectionRepository;
    private final CourseSectionModificationProposalRepository proposalRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public CourseSectionModificationRejecter(
            CourseSubjectSectionRepository sectionRepository,
            CourseSectionModificationProposalRepository proposalRepository,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.sectionRepository = sectionRepository;
        this.proposalRepository = proposalRepository;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void rejectModification(Long sectionId, String reason) {
        var section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new SectionNotFoundException(sectionId));
        var proposal = proposalRepository.findFirstByCourseSectionIdAndStatus(sectionId, SectionModificationStatus.PENDING)
                .orElseThrow(() -> new SectionModificationNotPendingException(sectionId));

        proposal.reject(reason, LocalDateTime.now(clock));
        proposalRepository.save(proposal);
        section.setPendingApproval(false);
        sectionRepository.save(section);
        eventPublisher.publishEvent(CourseSectionModificationRejectedEvent.rejectedFor(proposal));
    }
}
