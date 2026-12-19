package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.entity.SectionScheduleSlot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.red_escuela.backend.academicstructure.repository.SectionScheduleSlotRepository;

@Component
public class ClassroomUsageReader {

    public record SectionUse(String name, Integer capacity) {}

    public record Usage(int sectionCount, Integer minimumCapacity, List<SectionUse> sections) {
        public static Usage none() {
            return new Usage(0, null, List.of());
        }
    }

    private final SectionScheduleSlotRepository slotRepository;

    public ClassroomUsageReader(SectionScheduleSlotRepository slotRepository) {
        this.slotRepository = slotRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, Usage> readUsage(Collection<Long> classroomIds) {
        if (classroomIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Map<String, Integer>> byClassroom = new HashMap<>();
        for (SectionScheduleSlot slot : slotRepository.findSlotsOfActiveSectionsInClassrooms(classroomIds)) {
            var sections = byClassroom.computeIfAbsent(slot.getClassroom().getId(), id -> new TreeMap<>());
            if (slot.getSubjectSection() != null) {
                sections.put(slot.getSubjectSection().getName(), slot.getSubjectSection().getCapacity());
            } else {
                sections.put(slot.getCourseSection().getName(), slot.getCourseSection().getCapacity());
            }
        }
        Map<Long, Usage> result = new HashMap<>();
        byClassroom.forEach((id, sections) -> {
            var uses = sections.entrySet().stream().map(e -> new SectionUse(e.getKey(), e.getValue())).toList();
            Integer minimum = uses.stream().map(SectionUse::capacity).filter(c -> c != null).max(Integer::compare).orElse(null);
            result.put(id, new Usage(uses.size(), minimum, uses));
        });
        return result;
    }

    public Usage readUsage(Long classroomId) {
        return readUsage(List.of(classroomId)).getOrDefault(classroomId, Usage.none());
    }
}
