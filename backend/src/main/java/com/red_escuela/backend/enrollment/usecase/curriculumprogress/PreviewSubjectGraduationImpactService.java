package com.red_escuela.backend.enrollment.usecase.curriculumprogress;

import com.red_escuela.backend.enrollment.dto.SubjectGraduationImpactResponse;
import com.red_escuela.backend.enrollment.specialist.GraduationImpactedEnrollment;
import com.red_escuela.backend.enrollment.specialist.SubjectGraduationImpactFinder;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class PreviewSubjectGraduationImpactService implements PreviewSubjectGraduationImpactUseCase {

    private final SubjectGraduationImpactFinder subjectGraduationImpactFinder;

    public PreviewSubjectGraduationImpactService(SubjectGraduationImpactFinder subjectGraduationImpactFinder) {
        this.subjectGraduationImpactFinder = subjectGraduationImpactFinder;
    }

    @Override
    public SubjectGraduationImpactResponse previewSubjectGraduationImpact(Long subjectId, boolean excludedFromGraduation) {
        List<GraduationImpactedEnrollment> impacted =
                subjectGraduationImpactFinder.findImpacted(subjectId, excludedFromGraduation);
        return SubjectGraduationImpactResponse.of(subjectId, excludedFromGraduation, impacted);
    }
}
