package com.red_escuela.backend.approvals.dto;

public record PendingApprovalsCountResponse(
        long total,
        long graduations,
        long offerings,
        long evaluationConfigs,
        long exceptions,
        long gradePublications,
        long billingAuthorizations) {

    public static PendingApprovalsCountResponse of(long graduations, long offerings, long evaluationConfigs, long exceptions,
                                                    long gradePublications, long billingAuthorizations) {
        return new PendingApprovalsCountResponse(
                graduations + offerings + evaluationConfigs + exceptions + gradePublications + billingAuthorizations,
                graduations, offerings, evaluationConfigs, exceptions, gradePublications, billingAuthorizations);
    }
}
