package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.CourseSectionModificationProposal;
import com.red_escuela.backend.academicstructure.entity.SectionModificationStatus;
import com.red_escuela.backend.academicstructure.events.CourseSectionModificationApprovedEvent;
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
public class CourseSectionModificationApprover {

    private final CourseSubjectSectionRepository sectionRepository;
    private final CourseSectionModificationProposalRepository proposalRepository;
    private final SectionCycleApprovalGuard cycleApprovalGuard;
    private final CourseSectionScheduleWriter scheduleWriter;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public CourseSectionModificationApprover(
            CourseSubjectSectionRepository sectionRepository,
            CourseSectionModificationProposalRepository proposalRepository,
            CourseSectionScheduleWriter scheduleWriter,
            SectionCycleApprovalGuard cycleApprovalGuard,
            ApplicationEventPublisher eventPublisher,
            Clock clock
    ) {
        this.sectionRepository = sectionRepository;
        this.proposalRepository = proposalRepository;
        this.scheduleWriter = scheduleWriter;
        this.cycleApprovalGuard = cycleApprovalGuard;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    public void approveModification(Long sectionId) {
        var section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new SectionNotFoundException(sectionId));
        var proposal = proposalRepository.findFirstByCourseSectionIdAndStatus(sectionId, SectionModificationStatus.PENDING)
                .orElseThrow(() -> new SectionModificationNotPendingException(sectionId));

        cycleApprovalGuard.ensureCycleIsApproved(section);

        if (proposal.isReplacesSchedule()) {
            scheduleWriter.replace(section, proposal.getSlots());
        }

        proposal.approve(LocalDateTime.now(clock));
        proposalRepository.save(proposal);
        section.setPendingApproval(false);
        sectionRepository.save(section);
        eventPublisher.publishEvent(CourseSectionModificationApprovedEvent.approvedFor(proposal));
    }
}
