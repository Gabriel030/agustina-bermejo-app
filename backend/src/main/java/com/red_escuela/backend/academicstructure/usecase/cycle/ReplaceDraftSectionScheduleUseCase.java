package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.ReplaceSectionScheduleRequest;

public interface ReplaceDraftSectionScheduleUseCase {
    void replaceDraftSectionSchedule(Long sectionId, ReplaceSectionScheduleRequest request);
}
