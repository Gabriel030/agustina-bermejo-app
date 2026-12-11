package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.service.CourseSectionModificationRejecter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RejectCourseSectionModificationService implements RejectCourseSectionModificationUseCase {

    private final CourseSectionModificationRejecter rejecter;

    public RejectCourseSectionModificationService(CourseSectionModificationRejecter rejecter) {
        this.rejecter = rejecter;
    }

    @Override
    public void rejectModification(Long sectionId, String reason) {
        rejecter.rejectModification(sectionId, reason);
    }
}
