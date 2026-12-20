package com.red_escuela.backend.crm.collection.domain;

import java.time.LocalDate;

public record CollectionCaseRow(Long studentId, String studentName, String dni, int oldestDaysOverdue, int overdueInstallments,
                                CollectionPromiseState promiseState, Long assigneePersonId, String assigneeName,
                                LocalDate lastContactDate, LocalDate nextTaskDueDate, String nextTaskDescription) {

    public LastContactBucket lastContactBucket(LocalDate today) {
        return LastContactBucket.of(lastContactDate, today);
    }

    public NextTaskBucket nextTaskBucket(LocalDate today) {
        return NextTaskBucket.of(nextTaskDueDate, today);
    }
}
