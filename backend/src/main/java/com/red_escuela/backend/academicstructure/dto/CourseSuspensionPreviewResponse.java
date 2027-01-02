package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.api.CourseEditionSuspensionImpact;

import com.red_escuela.backend.shared.domain.Money;

public record CourseSuspensionPreviewResponse(int enrolledStudents, int waitlistedStudents, boolean billingEnabled, int installmentsToCancel,
                                              Money amountToCancel, int studentsWithCredit, Money amountToCredit, int blockedInvoices) {

    public static CourseSuspensionPreviewResponse from(CourseEditionSuspensionImpact impact) {
        return new CourseSuspensionPreviewResponse(impact.enrolledStudents(), impact.waitlistedStudents(), impact.billingEnabled(),
                impact.installmentsToCancel(), impact.amountToCancel(), impact.studentsWithCredit(), impact.amountToCredit(),
                impact.blockedInvoices());
    }
}
