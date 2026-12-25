package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.api.IntermediateTitleEligibilityView;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

public record IntermediateTitleEligibilityResponse(Long programEnrollmentId, Long planId,
                                                   boolean usesCredits, List<TitleEligibility> titles) {

    public record TitleEligibility(
            Long titleId,
            String name,
            LocalDate validFrom,
            @Schema(nullable = true) LocalDate validTo,
            @Schema(nullable = true) Integer minCredits,
            boolean eligible,
            @Schema(nullable = true) LocalDate eligibleSince,
            List<MissingSubject> missingSubjects,
            int accumulatedCredits,
            int missingCredits) {
    }

    public record MissingSubject(Long programSubjectId, Long subjectId, String subjectName, int credits) {
    }

    public static IntermediateTitleEligibilityResponse from(IntermediateTitleEligibilityView view) {
        return new IntermediateTitleEligibilityResponse(view.programEnrollmentId(), view.planId(), view.usesCredits(),
                view.titles().stream().map(IntermediateTitleEligibilityResponse::toTitle).toList());
    }

    private static TitleEligibility toTitle(IntermediateTitleEligibilityView.TitleEligibility title) {
        return new TitleEligibility(title.titleId(), title.name(), title.validFrom(), title.validTo(),
                title.minCredits(), title.eligible(), title.eligibleSince(),
                title.missingSubjects().stream().map(IntermediateTitleEligibilityResponse::toMissing).toList(),
                title.accumulatedCredits(), title.missingCredits());
    }

    private static MissingSubject toMissing(IntermediateTitleEligibilityView.MissingSubject entry) {
        return new MissingSubject(entry.programSubjectId(), entry.subjectId(), entry.subjectName(), entry.credits());
    }
}
