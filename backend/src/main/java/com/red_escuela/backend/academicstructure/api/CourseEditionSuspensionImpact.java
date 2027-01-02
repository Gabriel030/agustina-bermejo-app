package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.shared.domain.Money;

public record CourseEditionSuspensionImpact(int enrolledStudents, int waitlistedStudents, boolean billingEnabled, int installmentsToCancel,
                                            Money amountToCancel, int studentsWithCredit, Money amountToCredit, int blockedInvoices) {
}
