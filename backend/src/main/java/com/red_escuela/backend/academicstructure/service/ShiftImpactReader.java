package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.SectionShift;
import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import com.red_escuela.backend.academicstructure.entity.ShiftRange;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Component
public class ShiftImpactReader {

    private final SubjectSectionRepository subjectSectionRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final SectionScheduleSlotRepository slotRepository;

    public ShiftImpactReader(
            SubjectSectionRepository subjectSectionRepository,
            CourseSubjectSectionRepository courseSectionRepository,
            SectionScheduleSlotRepository slotRepository
    ) {
        this.subjectSectionRepository = subjectSectionRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.slotRepository = slotRepository;
    }

    @Transactional(readOnly = true)
    public List<String> sectionsLeftWithoutShift(Collection<ShiftRange> proposed) {
        Map<SectionShift, ShiftRange> byShift = new EnumMap<>(SectionShift.class);
        proposed.forEach(range -> byShift.put(range.getShift(), range));
        var affected = new TreeSet<String>();
        subjectSectionRepository.findActiveWithShift().forEach(section -> {
            if (!isOn(byShift, section.getShift())) {
                affected.add(section.getName());
            }
        });
        courseSectionRepository.findActiveWithShift().forEach(section -> {
            if (!isOn(byShift, section.getShift())) {
                affected.add(section.getName());
            }
        });
        for (SectionScheduleSlot slot : slotRepository.findSlotsOfActiveSections()) {
            var shift = slot.getSubjectSection() != null ? slot.getSubjectSection().getShift() : slot.getCourseSection().getShift();
            var name = slot.getSubjectSection() != null ? slot.getSubjectSection().getName() : slot.getCourseSection().getName();
            var range = shift == null ? null : byShift.get(shift);
            if (range != null && range.isActive() && !range.contains(slot.getStartTime(), slot.getEndTime())) {
                affected.add(name);
            }
        }
        return List.copyOf(affected);
    }

    private boolean isOn(Map<SectionShift, ShiftRange> byShift, SectionShift shift) {
        var range = byShift.get(shift);
        return range == null || range.isActive();
    }
}
