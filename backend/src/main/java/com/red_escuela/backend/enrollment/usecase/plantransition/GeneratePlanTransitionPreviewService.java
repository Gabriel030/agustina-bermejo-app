package com.red_escuela.backend.enrollment.usecase.plantransition;

import com.red_escuela.backend.enrollment.dto.PlanTransitionBatchResponse;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionBatchReader;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionPreviewGenerator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GeneratePlanTransitionPreviewService implements GeneratePlanTransitionPreviewUseCase {

    private final PlanTransitionPreviewGenerator previewGenerator;
    private final PlanTransitionBatchReader batchReader;

    public GeneratePlanTransitionPreviewService(PlanTransitionPreviewGenerator previewGenerator,
                                                PlanTransitionBatchReader batchReader) {
        this.previewGenerator = previewGenerator;
        this.batchReader = batchReader;
    }

    @Override
    public PlanTransitionBatchResponse generatePlanTransitionPreview(Long batchId) {
        previewGenerator.generate(batchId);
        return batchReader.get(batchId);
    }
}
