package com.red_escuela.backend.enrollment.usecase.curriculumprogress;

import com.red_escuela.backend.enrollment.dto.SubjectGraduationImpactResponse;

public interface PreviewSubjectGraduationImpactUseCase {
    SubjectGraduationImpactResponse previewSubjectGraduationImpact(Long subjectId, boolean excludedFromGraduation);
}
