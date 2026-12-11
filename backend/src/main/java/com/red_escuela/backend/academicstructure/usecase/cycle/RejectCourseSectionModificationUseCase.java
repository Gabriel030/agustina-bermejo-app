package com.red_escuela.backend.academicstructure.usecase.cycle;

public interface RejectCourseSectionModificationUseCase {
    void rejectModification(Long sectionId, String reason);
}
