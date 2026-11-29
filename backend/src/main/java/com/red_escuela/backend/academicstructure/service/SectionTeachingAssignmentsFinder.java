package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.InstructorActiveSectionsFinder;
import com.red_escuela.backend.identity.api.StaffTeachingAssignmentsPort;
import com.red_escuela.backend.identity.api.TeachingAssignmentKind;
import com.red_escuela.backend.identity.api.TeachingAssignmentView;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class SectionTeachingAssignmentsFinder implements StaffTeachingAssignmentsPort {
    private final InstructorActiveSectionsFinder instructorActiveSectionsFinder;

    private final Clock clock;

    public SectionTeachingAssignmentsFinder(InstructorActiveSectionsFinder instructorActiveSectionsFinder, Clock clock) {
        this.instructorActiveSectionsFinder = instructorActiveSectionsFinder;
        this.clock = clock;
    }

    @Override
    public List<TeachingAssignmentView> findActiveTeachingAssignments(Long personId) {
        return instructorActiveSectionsFinder.findActiveSectionsOfPerson(personId, LocalDateTime.now(clock)).stream()
                .map(section -> new TeachingAssignmentView(TeachingAssignmentKind.COMMISSION, section.id(), section.name()))
                .toList();
    }
}
