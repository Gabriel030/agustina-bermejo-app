package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.PrerequisiteRemovalPreviewResponse;

public interface PreviewPrerequisiteRemovalUseCase {
    PrerequisiteRemovalPreviewResponse previewPrerequisiteRemoval(Long prerequisiteId);
}
