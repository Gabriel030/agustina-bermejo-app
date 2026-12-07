package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentApplicationResponse;
import com.red_escuela.backend.enrollment.service.ProgramApplicationStudentViews;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListMyProgramEnrollmentApplicationViewsService implements ListMyProgramEnrollmentApplicationViewsUseCase {

    private final ProgramApplicationStudentViews studentViews;

    public ListMyProgramEnrollmentApplicationViewsService(ProgramApplicationStudentViews studentViews) {
        this.studentViews = studentViews;
    }

    @Override
    public List<ProgramEnrollmentApplicationResponse> list(Long studentId) {
        return studentViews.viewsOfStudent(studentId);
    }
}
