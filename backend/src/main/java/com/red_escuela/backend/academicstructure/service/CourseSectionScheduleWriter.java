package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.ProposedSlot;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.exception.SectionScheduleConflictException;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class CourseSectionScheduleWriter {

    private final SectionScheduleSlotRepository slotRepository;
    private final SectionConflictChecker conflictChecker;
    private final ClassroomRepository classroomRepository;

    public CourseSectionScheduleWriter(SectionScheduleSlotRepository slotRepository,
                                       SectionConflictChecker conflictChecker,
                                       ClassroomRepository classroomRepository) {
        this.slotRepository = slotRepository;
        this.conflictChecker = conflictChecker;
        this.classroomRepository = classroomRepository;
    }

    @Transactional
    public void replace(CourseSubjectSection section, List<ProposedSlot> slots) {
        classroomRepository.lockAllByIdOrdered(slots.stream()
                .map(slot -> slot.getClassroom().getId())
                .collect(Collectors.toSet()));
        var current = slotRepository.findByCourseSectionId(section.getId());
        Set<Long> currentIds = current.stream().map(SectionScheduleSlot::getId).collect(Collectors.toSet());
        for (var proposed : slots) {
            proposed.getClassroom().ensureCanHost(section.getCapacity());
            conflictChecker.checkClassroomAvailabilityIgnoringSlots(
                    SchedulePeriods.of(section), proposed.getClassroom().getId(), proposed.getDayOfWeek(),
                    proposed.getStartTime(), proposed.getEndTime(), currentIds);
            conflictChecker.checkCourseSectionInstructorsAvailability(
                    SchedulePeriods.of(section), section.getId(), proposed.getDayOfWeek(),
                    proposed.getStartTime(), proposed.getEndTime(), currentIds);
        }
        slotRepository.deleteAll(current);
        slotRepository.flush();
        slots.forEach(proposed -> save(section, proposed));
    }

    private void save(CourseSubjectSection section, ProposedSlot proposed) {
        var slot = new SectionScheduleSlot();
        slot.setCourseSection(section);
        slot.setClassroom(proposed.getClassroom());
        slot.setDayOfWeek(proposed.getDayOfWeek());
        slot.setStartTime(proposed.getStartTime());
        slot.setEndTime(proposed.getEndTime());
        try {
            slotRepository.saveAndFlush(slot);
        } catch (DataIntegrityViolationException e) {
            if (ScheduleExclusionViolation.isClassroomOverlap(e)) {
                throw new SectionScheduleConflictException(
                        proposed.getClassroom().getId(), proposed.getDayOfWeek(), proposed.getStartTime(), proposed.getEndTime());
            }
            throw e;
        }
    }
}
