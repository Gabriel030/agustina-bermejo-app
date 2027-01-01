package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.api.TermPeriodView;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionInstructorRepository;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionInstructorRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SectionReactivationAvailabilityChecker {

    private final SectionScheduleSlotRepository slotRepository;
    private final ClassroomRepository classroomRepository;
    private final SectionConflictChecker conflictChecker;
    private final SubjectSectionInstructorRepository subjectInstructorRepository;
    private final CourseSubjectSectionInstructorRepository courseInstructorRepository;

    public SectionReactivationAvailabilityChecker(SectionScheduleSlotRepository slotRepository,
                                                  ClassroomRepository classroomRepository,
                                                  SectionConflictChecker conflictChecker,
                                                  SubjectSectionInstructorRepository subjectInstructorRepository,
                                                  CourseSubjectSectionInstructorRepository courseInstructorRepository) {
        this.slotRepository = slotRepository;
        this.classroomRepository = classroomRepository;
        this.conflictChecker = conflictChecker;
        this.subjectInstructorRepository = subjectInstructorRepository;
        this.courseInstructorRepository = courseInstructorRepository;
    }

    public void checkSubjectSectionCanBeReactivated(SubjectSection section) {
        List<SectionScheduleSlot> slots = slotRepository.findBySubjectSectionId(section.getId());
        checkClassroomsAvailability(SchedulePeriods.of(section), slots);
        List<Long> instructorIds = subjectInstructorRepository.findBySectionId(section.getId()).stream()
                .map(link -> link.getInstructor().getId())
                .toList();
        checkInstructorsAvailability(SchedulePeriods.of(section), instructorIds, slots);
    }

    public void checkCourseSectionCanBeReactivated(CourseSubjectSection section) {
        checkCourseSectionFitsPeriod(section, SchedulePeriods.of(section));
    }

    public void checkOccupyingCourseSectionsFitPeriod(AcademicOfferingCycle cycle, List<CourseSubjectSection> sections,
                                                      TermPeriodView period) {
        boolean cycleReservesSlots = cycle.getStatus() == AcademicOfferingCycleStatus.DRAFT
                || cycle.getStatus() == AcademicOfferingCycleStatus.PENDING_APPROVAL;
        sections.stream()
                .filter(section -> cycleReservesSlots || section.getStatus() == StatusType.ACTIVE)
                .forEach(section -> checkCourseSectionFitsPeriod(section, period));
    }

    private void checkCourseSectionFitsPeriod(CourseSubjectSection section, TermPeriodView period) {
        List<SectionScheduleSlot> slots = slotRepository.findByCourseSectionId(section.getId());
        checkClassroomsAvailability(period, slots);
        List<Long> instructorIds = courseInstructorRepository.findBySectionId(section.getId()).stream()
                .map(link -> link.getInstructor().getId())
                .toList();
        checkInstructorsAvailability(period, instructorIds, slots);
    }

    private void checkClassroomsAvailability(TermPeriodView period, List<SectionScheduleSlot> slots) {
        if (slots.isEmpty()) {
            return;
        }
        classroomRepository.lockAllByIdOrdered(slots.stream()
                .map(slot -> slot.getClassroom().getId())
                .collect(Collectors.toSet()));
        Set<Long> ownSlotIds = slots.stream().map(SectionScheduleSlot::getId).collect(Collectors.toSet());
        for (SectionScheduleSlot slot : slots) {
            conflictChecker.checkClassroomAvailabilityIgnoringSlots(
                    period, slot.getClassroom().getId(), slot.getDayOfWeek(), slot.getStartTime(), slot.getEndTime(), ownSlotIds);
        }
    }

    private void checkInstructorsAvailability(TermPeriodView period, List<Long> instructorIds, List<SectionScheduleSlot> slots) {
        for (Long instructorId : instructorIds) {
            conflictChecker.checkInstructorAvailability(period, instructorId, slots);
        }
    }
}
