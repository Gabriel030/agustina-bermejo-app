package com.red_escuela.backend.academicstructure.usecase.prerequisite;

import com.red_escuela.backend.academicstructure.dto.PrerequisiteRemovalPreviewResponse;
import com.red_escuela.backend.academicstructure.service.PrerequisiteRemovalImpactReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PreviewPrerequisiteRemovalService implements PreviewPrerequisiteRemovalUseCase {

    private final PrerequisiteRemovalImpactReader impactReader;

    public PreviewPrerequisiteRemovalService(PrerequisiteRemovalImpactReader impactReader) {
        this.impactReader = impactReader;
    }

    @Override
    public PrerequisiteRemovalPreviewResponse previewPrerequisiteRemoval(Long prerequisiteId) {
        return impactReader.previewRemoval(prerequisiteId);
    }
}
