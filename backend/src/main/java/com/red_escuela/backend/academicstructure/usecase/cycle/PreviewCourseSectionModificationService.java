package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.ModifySectionRequest;
import com.red_escuela.backend.academicstructure.dto.SectionModificationPreviewResponse;
import com.red_escuela.backend.academicstructure.service.CourseSectionModificationPreviewer;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PreviewCourseSectionModificationService implements PreviewCourseSectionModificationUseCase {

    private final CourseSectionModificationPreviewer previewer;

    public PreviewCourseSectionModificationService(CourseSectionModificationPreviewer previewer) {
        this.previewer = previewer;
    }

    @Override
    public SectionModificationPreviewResponse preview(Long sectionId, ModifySectionRequest request) {
        return previewer.previewModification(sectionId, request);
    }
}
