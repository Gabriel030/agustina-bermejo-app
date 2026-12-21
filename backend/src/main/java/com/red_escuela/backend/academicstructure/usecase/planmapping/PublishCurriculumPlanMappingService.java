package com.red_escuela.backend.academicstructure.usecase.planmapping;

import com.red_escuela.backend.academicstructure.dto.CurriculumPlanMappingResponse;
import com.red_escuela.backend.academicstructure.service.PlanMappingPublisher;
import com.red_escuela.backend.academicstructure.service.PlanMappingReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class PublishCurriculumPlanMappingService implements PublishCurriculumPlanMappingUseCase {

    private final PlanMappingPublisher publisher;
    private final PlanMappingReader reader;

    public PublishCurriculumPlanMappingService(PlanMappingPublisher publisher, PlanMappingReader reader) {
        this.publisher = publisher;
        this.reader = reader;
    }

    @Override
    public CurriculumPlanMappingResponse publishCurriculumPlanMapping(Long mappingId) {
        publisher.publish(mappingId);
        return reader.get(mappingId);
    }
}
