package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.domain.AccountCreditAllocationHistoryEntry;

import java.util.List;

public interface ListAccountCreditAllocationsUseCase {
    List<AccountCreditAllocationHistoryEntry> listAllocationsOfStudent(Long studentId);
}
