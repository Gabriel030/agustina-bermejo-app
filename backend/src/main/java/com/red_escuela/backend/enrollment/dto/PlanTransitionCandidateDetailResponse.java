package com.red_escuela.backend.enrollment.dto;

import com.red_escuela.backend.enrollment.policy.TransitionEnrollmentStanding;
import java.time.LocalDate;
import java.util.List;

public record PlanTransitionCandidateDetailResponse(PlanTransitionCandidateSummaryResponse candidate,
                                                    String factsHash, TransitionEnrollmentStanding standing,
                                                    boolean hasOtherEnrollment, boolean graduationRequestOpen,
                                                    LocalDate cohortStart, LocalDate expectedGraduationOn,
                                                    LocalDate effectiveFrom,
                                                    List<PlanTransitionSubjectEffectResponse> kept,
                                                    List<PlanTransitionSubjectEffectResponse> newlyRequired,
                                                    List<PlanTransitionSubjectEffectResponse> stillRequired,
                                                    List<PlanTransitionSubjectEffectResponse> noLongerRequired,
                                                    List<PlanTransitionSubjectFactResponse> subjectFacts) {
}
