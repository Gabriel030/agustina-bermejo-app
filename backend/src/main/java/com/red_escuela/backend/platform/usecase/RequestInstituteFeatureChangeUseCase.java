package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteFeatureChangeEntry;
import com.red_escuela.backend.platform.domain.RequestInstituteFeatureChangeCommand;

public interface RequestInstituteFeatureChangeUseCase {

    InstituteFeatureChangeEntry requestInstituteFeatureChange(RequestInstituteFeatureChangeCommand command);
}
