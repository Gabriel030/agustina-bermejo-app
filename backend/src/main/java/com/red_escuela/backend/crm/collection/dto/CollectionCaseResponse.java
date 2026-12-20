package com.red_escuela.backend.crm.collection.dto;

import com.red_escuela.backend.crm.collection.domain.CollectionPromiseState;
import org.springframework.lang.Nullable;

public record CollectionCaseResponse(Long studentId, String studentName, String dni, @Nullable Integer oldestDaysOverdue,
                                     @Nullable Integer overdueInstallments, boolean inOverdueList,
                                     CollectionPromiseState promiseState, @Nullable Long assigneePersonId,
                                     @Nullable String assigneeName, long version) {
}
