package com.red_escuela.backend.billing.payment.usecase;

import com.red_escuela.backend.billing.payment.domain.AccountCreditAllocationHistoryEntry;
import com.red_escuela.backend.billing.payment.service.StudentAllocationHistoryReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListAccountCreditAllocationsService implements ListAccountCreditAllocationsUseCase {
    private final StudentAllocationHistoryReader historyReader;

    public ListAccountCreditAllocationsService(StudentAllocationHistoryReader historyReader) {
        this.historyReader = historyReader;
    }

    @Override
    public List<AccountCreditAllocationHistoryEntry> listAllocationsOfStudent(Long studentId) {
        return historyReader.listAllocationsOfStudentNewestFirst(studentId);
    }
}
