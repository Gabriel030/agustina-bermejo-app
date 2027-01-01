package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.ReplaceSectionScheduleRequest;
import com.red_escuela.backend.academicstructure.service.CourseSectionDraftScheduleTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReplaceDraftSectionScheduleService implements ReplaceDraftSectionScheduleUseCase {

    private final CourseSectionDraftScheduleTransaction draftScheduleTransaction;

    public ReplaceDraftSectionScheduleService(CourseSectionDraftScheduleTransaction draftScheduleTransaction) {
        this.draftScheduleTransaction = draftScheduleTransaction;
    }

    @Override
    public void replaceDraftSectionSchedule(Long sectionId, ReplaceSectionScheduleRequest request) {
        draftScheduleTransaction.replace(sectionId, request);
    }
}
