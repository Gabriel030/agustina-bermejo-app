package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.CourseSuspensionPreviewResponse;
import com.red_escuela.backend.academicstructure.service.CourseSuspender;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PreviewCourseSuspensionService implements PreviewCourseSuspensionUseCase {

    private final CourseSuspender suspender;

    public PreviewCourseSuspensionService(CourseSuspender suspender) {
        this.suspender = suspender;
    }

    @Override
    public CourseSuspensionPreviewResponse previewCourseSuspension(Long cycleId) {
        return suspender.preview(cycleId);
    }
}
