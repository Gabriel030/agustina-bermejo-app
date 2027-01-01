package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.CourseSuspensionPreviewResponse;

public interface PreviewCourseSuspensionUseCase {

    CourseSuspensionPreviewResponse previewCourseSuspension(Long cycleId);
}
