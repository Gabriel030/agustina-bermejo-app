package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.ReplaceSectionScheduleRequest;
import com.red_escuela.backend.academicstructure.entity.ProposedSlot;
import com.red_escuela.backend.academicstructure.exception.ClassroomNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SectionModificationCycleClosedException;
import com.red_escuela.backend.academicstructure.exception.SectionNotFoundException;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseSectionDraftScheduleTransaction {

    private final CourseSubjectSectionRepository sectionRepository;
    private final ClassroomRepository classroomRepository;
    private final SectionShiftSlotGuard shiftSlotGuard;
    private final CourseSectionScheduleWriter scheduleWriter;

    public CourseSectionDraftScheduleTransaction(CourseSubjectSectionRepository sectionRepository,
                                                 ClassroomRepository classroomRepository,
                                                 SectionShiftSlotGuard shiftSlotGuard,
                                                 CourseSectionScheduleWriter scheduleWriter) {
        this.sectionRepository = sectionRepository;
        this.classroomRepository = classroomRepository;
        this.shiftSlotGuard = shiftSlotGuard;
        this.scheduleWriter = scheduleWriter;
    }

    @Transactional
    public void replace(Long sectionId, ReplaceSectionScheduleRequest request) {
        var section = sectionRepository.findById(sectionId)
                .orElseThrow(() -> new SectionNotFoundException(sectionId));
        var cycle = section.getAcademicOfferingCycle();
        if (cycle == null) {
            throw new SectionModificationCycleClosedException(sectionId);
        }
        cycle.ensureEditable();
        var slots = request.slots().stream()
                .map(slot -> {
                    shiftSlotGuard.ensureInsideShift(section.getShift(), slot.startTime(), slot.endTime());
                    var classroom = classroomRepository.findById(slot.classroomId())
                            .orElseThrow(() -> new ClassroomNotFoundException(slot.classroomId()));
                    return new ProposedSlot(classroom, slot.dayOfWeek(), slot.startTime(), slot.endTime());
                })
                .toList();
        scheduleWriter.replace(section, slots);
    }
}
