package com.red_escuela.backend.crm.collection.dto;

import com.red_escuela.backend.crm.collection.domain.CollectionCaseRow;
import com.red_escuela.backend.crm.collection.domain.CollectionPromiseState;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.time.LocalDate;

public record CollectionCaseRowResponse(Long studentId, String studentName, String dni, int oldestDaysOverdue,
                                        int overdueInstallments, CollectionPromiseState promiseState,
                                        @Schema(description = "Opcional; null si nadie lo tomó") @Nullable Long assigneePersonId,
                                        @Nullable String assigneeName,
                                        @Schema(description = "Opcional; null si nunca se lo contactó") @Nullable LocalDate lastContactDate,
                                        @Nullable LocalDate nextTaskDueDate, @Nullable String nextTaskDescription) {

    public static CollectionCaseRowResponse from(CollectionCaseRow row) {
        return new CollectionCaseRowResponse(row.studentId(), row.studentName(), row.dni(), row.oldestDaysOverdue(),
                row.overdueInstallments(), row.promiseState(), row.assigneePersonId(), row.assigneeName(),
                row.lastContactDate(), row.nextTaskDueDate(), row.nextTaskDescription());
    }
}
