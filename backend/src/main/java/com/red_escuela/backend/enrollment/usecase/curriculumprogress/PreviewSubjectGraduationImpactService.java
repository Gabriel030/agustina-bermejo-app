package com.red_escuela.backend.enrollment.usecase.curriculumprogress;

import com.red_escuela.backend.enrollment.dto.SubjectGraduationImpactResponse;
import com.red_escuela.backend.enrollment.dto.SubjectGraduationImpactResponse.GraduationImpactEnrollmentResponse;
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
        List<GraduationImpactEnrollmentResponse> affected = impacted.stream().map(this::affectedOf).toList();
        return new SubjectGraduationImpactResponse(subjectId, excludedFromGraduation, affected.size(), affected);
    }

    private GraduationImpactEnrollmentResponse affectedOf(GraduationImpactedEnrollment impacted) {
        return new GraduationImpactEnrollmentResponse(impacted.programEnrollmentId(), impacted.studentName(),
                impacted.subjectApproved(), impacted.eligibleToCompleteNow(), impacted.eligibleToCompleteAfter());
    }
}
