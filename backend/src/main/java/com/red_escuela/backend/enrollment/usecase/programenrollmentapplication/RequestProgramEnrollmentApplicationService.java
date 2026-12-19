package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.service.ProgramApplicationRegistrar;
import com.red_escuela.backend.identity.api.VerifiedEmailRequirement;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RequestProgramEnrollmentApplicationService implements RequestProgramEnrollmentApplicationUseCase {

    private final ProgramApplicationRegistrar applicationRegistrar;
    private final VerifiedEmailRequirement verifiedEmailRequirement;

    public RequestProgramEnrollmentApplicationService(ProgramApplicationRegistrar applicationRegistrar,
                                                      VerifiedEmailRequirement verifiedEmailRequirement) {
        this.applicationRegistrar = applicationRegistrar;
        this.verifiedEmailRequirement = verifiedEmailRequirement;
    }

    @Override
    public ProgramEnrollmentApplication request(RequestProgramEnrollmentApplicationCommand command) {
        verifiedEmailRequirement.requireForPerson(command.student().getPerson());
        return applicationRegistrar.register(command.student(), command.programId(), command.cohortId());
    }
}
