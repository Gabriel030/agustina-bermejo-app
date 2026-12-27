package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.SectionScheduleFinder;
import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import com.red_escuela.backend.enrollment.dto.SectionEnrollmentResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class SectionEnrollmentSlotsFactory {

    private final SectionScheduleFinder sectionScheduleFinder;

    public SectionEnrollmentSlotsFactory(SectionScheduleFinder sectionScheduleFinder) {
        this.sectionScheduleFinder = sectionScheduleFinder;
    }

    public SectionEnrollmentResponse withSlots(SectionEnrollmentResponse response) {
        return response.withSlots(sectionScheduleFinder.findProgramSectionSlots(response.sectionId()));
    }

    public List<SectionEnrollmentResponse> withSlots(List<SectionEnrollmentResponse> responses) {
        List<Long> sectionIds = responses.stream().map(SectionEnrollmentResponse::sectionId).distinct().toList();
        Map<Long, List<SectionSlotView>> slotsBySectionId = sectionScheduleFinder.findProgramSectionSlots(sectionIds);
        return responses.stream()
                .map(response -> response.withSlots(slotsBySectionId.getOrDefault(response.sectionId(), List.of())))
                .toList();
    }
}
