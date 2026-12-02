package com.red_escuela.backend.identity.api;

public record InstitutionAcademicSettings(int justificationDeadlineBusinessDays, int evaluationConfigDueDays, boolean announcementEmailEnabled,
                                          int approvalPendingValidityYears) {
    public static final InstitutionAcademicSettings DEFAULTS = new InstitutionAcademicSettings(5, 15, false, 5);
}
