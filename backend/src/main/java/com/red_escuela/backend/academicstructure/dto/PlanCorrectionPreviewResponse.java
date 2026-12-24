package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.PlanCorrectionImpact;
import com.red_escuela.backend.academicstructure.domain.PlanCorrectionImpact.StudentImpact;
import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;

import java.util.List;

public record PlanCorrectionPreviewResponse(PlanCorrectionType type, boolean hardens, String fingerprint,
                                            Group canNowEnroll, Group nowFailing, Group graduationBroken,
                                            int unchanged) {

    private static final int SAMPLE_SIZE = 10;

    public record Group(int count, List<StudentImpact> sample, List<StudentImpact> all) {
        static Group of(List<StudentImpact> impacts) {
            List<StudentImpact> sample = impacts.stream().limit(SAMPLE_SIZE).toList();
            return new Group(impacts.size(), sample, impacts);
        }
    }

    public static PlanCorrectionPreviewResponse from(PlanCorrectionType type, String fingerprint,
                                                     PlanCorrectionImpact impact) {
        return new PlanCorrectionPreviewResponse(type, type.hardens(), fingerprint,
                Group.of(impact.canNowEnroll()), Group.of(impact.nowFailing()), Group.of(impact.graduationBroken()),
                impact.unchanged());
    }
}
