package com.red_escuela.backend.academicstructure.usecase.cycle;

import com.red_escuela.backend.academicstructure.dto.ModifySectionRequest;
import com.red_escuela.backend.academicstructure.service.CourseSectionModificationRequester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestCourseSectionModificationService implements RequestCourseSectionModificationUseCase {

    private final CourseSectionModificationRequester requester;

    public RequestCourseSectionModificationService(CourseSectionModificationRequester requester) {
        this.requester = requester;
    }

    @Override
    public void requestModification(Long sectionId, ModifySectionRequest request) {
        requester.requestModification(sectionId, request);
    }
}
