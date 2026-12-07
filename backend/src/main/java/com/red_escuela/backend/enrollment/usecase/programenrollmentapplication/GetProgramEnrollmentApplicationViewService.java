package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentApplicationResponse;
import com.red_escuela.backend.enrollment.service.ProgramApplicationStudentViews;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetProgramEnrollmentApplicationViewService implements GetProgramEnrollmentApplicationViewUseCase {

    private final ProgramApplicationStudentViews studentViews;

    public GetProgramEnrollmentApplicationViewService(ProgramApplicationStudentViews studentViews) {
        this.studentViews = studentViews;
    }

    @Override
    public ProgramEnrollmentApplicationResponse get(Long applicationId) {
        return studentViews.viewOfApplication(applicationId);
    }
}
