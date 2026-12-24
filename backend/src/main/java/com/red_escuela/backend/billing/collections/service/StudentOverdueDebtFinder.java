package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.collections.repository.StudentUnpaidDocumentsQuery;
import com.red_escuela.backend.billing.collections.repository.StudentUnpaidDocumentsQuery.StudentUnprotectedUnpaidDocument;
import com.red_escuela.backend.billing.collections.repository.StudentUnpaidDocumentsQuery.UnprotectedUnpaidDocument;
import com.red_escuela.backend.billing.configuration.domain.LatePaymentTerms;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class StudentOverdueDebtFinder {

    private static final String ARS = "ARS";

    private final StudentUnpaidDocumentsQuery unpaidDocuments;
    private final PendingReceiptProtectionWindow protectionWindow;
    private final BillingConfigurationReader configurationReader;

    public StudentOverdueDebtFinder(StudentUnpaidDocumentsQuery unpaidDocuments, PendingReceiptProtectionWindow protectionWindow,
                                    BillingConfigurationReader configurationReader) {
        this.unpaidDocuments = unpaidDocuments;
        this.protectionWindow = protectionWindow;
        this.configurationReader = configurationReader;
    }

    @Transactional(readOnly = true)
    public boolean hasOverdueDebt(Long studentId, LocalDate today) {
        Map<LocalDate, Integer> graceByDueDate = new HashMap<>();
        return unpaidDocuments.findUnprotectedDueBefore(studentId, today, protectionWindow.earliestProtectedUploadDateAsOf(today)).stream()
                .anyMatch(document -> isPastGrace(document, today, graceByDueDate));
    }

    @Transactional(readOnly = true)
    public Set<Long> findStudentIdsWithOverdueDebt(Collection<Long> studentIds, LocalDate today) {
        if (studentIds.isEmpty()) {
            return Set.of();
        }
        Map<LocalDate, Integer> graceByDueDate = new HashMap<>();
        return unpaidDocuments.findUnprotectedDueBefore(studentIds, today, protectionWindow.earliestProtectedUploadDateAsOf(today)).stream()
                .filter(entry -> isPastGrace(entry.document(), today, graceByDueDate))
                .map(StudentUnprotectedUnpaidDocument::studentId)
                .collect(Collectors.toSet());
    }

    @Transactional(readOnly = true)
    public Map<Long, OverdueDebtTotals> summarizeArsOverdueDebt(Collection<Long> studentIds, LocalDate today) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        Map<LocalDate, Integer> graceByDueDate = new HashMap<>();
        Map<Long, OverdueDebtTotals> totals = new HashMap<>();
        unpaidDocuments.findUnprotectedDueBefore(studentIds.stream().distinct().toList(), today, protectionWindow.earliestProtectedUploadDateAsOf(today)).stream()
                .filter(entry -> ARS.equals(entry.document().currency()))
                .filter(entry -> isPastGrace(entry.document(), today, graceByDueDate))
                .forEach(entry -> totals.merge(entry.studentId(), new OverdueDebtTotals(entry.document().outstandingAmount(), 1),
                        OverdueDebtTotals::plus));
        return totals;
    }

    @Transactional(readOnly = true)
    public int countOverdueDocumentsCountingPendingReceipts(Long studentId, LocalDate today, Set<String> countedInvoiceTypes,
                                                            Set<Long> invoiceIdsBeingPaid) {
        Map<LocalDate, Integer> graceByDueDate = new HashMap<>();
        return (int) unpaidDocuments.findUnprotectedDueBefore(studentId, today, today.plusDays(1)).stream()
                .filter(document -> !invoiceIdsBeingPaid.contains(document.invoiceId()))
                .filter(document -> countedInvoiceTypes.isEmpty() || countedInvoiceTypes.contains(document.invoiceType()))
                .filter(document -> isPastGrace(document, today, graceByDueDate))
                .count();
    }

    @Transactional(readOnly = true)
    public OverdueDocumentsDetail describeOverdueDocumentsCountingPendingReceipts(Long studentId, LocalDate today, Set<String> countedInvoiceTypes) {
        Map<LocalDate, Integer> graceByDueDate = new HashMap<>();
        List<UnprotectedUnpaidDocument> overdueDocuments = unpaidDocuments.findUnprotectedDueBefore(studentId, today, today.plusDays(1)).stream()
                .filter(document -> countedInvoiceTypes.isEmpty() || countedInvoiceTypes.contains(document.invoiceType()))
                .filter(document -> isPastGrace(document, today, graceByDueDate))
                .toList();
        BigDecimal arsOutstandingAmount = overdueDocuments.stream()
                .filter(document -> ARS.equals(document.currency()))
                .map(UnprotectedUnpaidDocument::outstandingAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean anyUnderReview = overdueDocuments.stream().anyMatch(UnprotectedUnpaidDocument::underReview);
        return new OverdueDocumentsDetail(arsOutstandingAmount, anyUnderReview);
    }

    @Transactional(readOnly = true)
    public Map<Long, Integer> countOverdueDocumentsCountingPendingReceiptsByStudent(Collection<Long> studentIds, LocalDate today, Set<String> countedInvoiceTypes) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        Map<LocalDate, Integer> graceByDueDate = new HashMap<>();
        return unpaidDocuments.findUnprotectedDueBefore(studentIds.stream().distinct().toList(), today, today.plusDays(1)).stream()
                .filter(entry -> countedInvoiceTypes.isEmpty() || countedInvoiceTypes.contains(entry.document().invoiceType()))
                .filter(entry -> isPastGrace(entry.document(), today, graceByDueDate))
                .collect(Collectors.groupingBy(StudentUnprotectedUnpaidDocument::studentId, Collectors.collectingAndThen(Collectors.counting(), Long::intValue)));
    }

    public record OverdueDocumentsDetail(BigDecimal arsOutstandingAmount, boolean anyUnderReview) {
    }

    public record OverdueDebtTotals(BigDecimal totalDue, int overdueInstallments) {

        OverdueDebtTotals plus(OverdueDebtTotals other) {
            return new OverdueDebtTotals(totalDue.add(other.totalDue), overdueInstallments + other.overdueInstallments);
        }
    }

    private boolean isPastGrace(UnprotectedUnpaidDocument document, LocalDate today, Map<LocalDate, Integer> graceByDueDate) {
        if (document.markedOverdue()) {
            return true;
        }
        int grace = graceByDueDate.computeIfAbsent(document.dueDate(), this::gracePeriodDaysOf);
        return today.isAfter(document.dueDate().plusDays(grace));
    }

    private int gracePeriodDaysOf(LocalDate dueDate) {
        return configurationReader.findLatePaymentSettingsEffectiveOn(dueDate)
                .or(configurationReader::findFirstLatePaymentSettings)
                .map(LatePaymentTerms::gracePeriodDays)
                .orElse(0);
    }
}
