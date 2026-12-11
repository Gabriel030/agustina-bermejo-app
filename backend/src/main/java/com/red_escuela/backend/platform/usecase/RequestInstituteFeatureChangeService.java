package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteFeatureChangeEntry;
import com.red_escuela.backend.platform.domain.RequestInstituteFeatureChangeCommand;
import com.red_escuela.backend.platform.specialist.InstituteFeatureChangeRequester;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestInstituteFeatureChangeService implements RequestInstituteFeatureChangeUseCase {

    private final InstituteFeatureChangeRequester featureChangeRequester;

    public RequestInstituteFeatureChangeService(InstituteFeatureChangeRequester featureChangeRequester) {
        this.featureChangeRequester = featureChangeRequester;
    }

    @Override
    public InstituteFeatureChangeEntry requestInstituteFeatureChange(RequestInstituteFeatureChangeCommand command) {
        return featureChangeRequester.request(command);
    }
}
