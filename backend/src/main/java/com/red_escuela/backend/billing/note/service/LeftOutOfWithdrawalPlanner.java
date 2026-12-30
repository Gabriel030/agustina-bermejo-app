package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.service.InvoicesAwaitingWithdrawalAnnulment;
import com.red_escuela.backend.billing.note.domain.WithdrawalCancellationPlan;
import com.red_escuela.backend.billing.note.domain.WithdrawalCancellationPlanner;
import com.red_escuela.backend.enrollment.api.WithdrawalFactsFinder;
import com.red_escuela.backend.enrollment.api.WithdrawnEnrollmentFacts;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class LeftOutOfWithdrawalPlanner implements InvoicesAwaitingWithdrawalAnnulment {
    private static final Set<InvoicePaymentStatus> UNPAID = Set.of(InvoicePaymentStatus.PENDING, InvoicePaymentStatus.OVERDUE);

    private final WithdrawalInvoiceAccess invoiceAccess;
    private final WithdrawalFactsFinder withdrawalFacts;

    public LeftOutOfWithdrawalPlanner(WithdrawalInvoiceAccess invoiceAccess, WithdrawalFactsFinder withdrawalFacts) {
        this.invoiceAccess = invoiceAccess;
        this.withdrawalFacts = withdrawalFacts;
    }

    public Optional<LeftOutAnnulment> planAnnulmentOf(Invoice invoice) {
        if (invoice.getDocumentStatus() != InvoiceDocumentStatus.ISSUED || !UNPAID.contains(invoice.getPaymentStatus())) {
            return Optional.empty();
        }
        Optional<WithdrawnEnrollmentFacts> found = findVoluntaryWithdrawalOf(invoice);
        if (found.isEmpty() || invoiceAccess.wasInWithdrawalCancellationRequest(invoice.getId())) {
            return Optional.empty();
        }
        WithdrawnEnrollmentFacts withdrawal = found.get();
        Set<Long> withPendingRequest = invoiceAccess.findInvoiceIdsWithPendingAuthorizationRequest(List.of(invoice.getId()));
        WithdrawalCancellationPlan plan = new WithdrawalCancellationPlanner(YearMonth.from(withdrawal.effectiveDate()), withdrawal.registeredOn(),
                invoiceAccess::findTermStartOfTemplate).planFor(List.of(invoice), withPendingRequest);
        if (plan.automaticInvoiceIds().isEmpty() && plan.requestItems().isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new LeftOutAnnulment(plan, withdrawal));
    }

    @Override
    public Set<Long> findInvoiceIdsAwaitingWithdrawalAnnulment(Collection<Invoice> invoices) {
        return invoices.stream().filter(invoice -> planAnnulmentOf(invoice).isPresent()).map(Invoice::getId).collect(Collectors.toSet());
    }

    private Optional<WithdrawnEnrollmentFacts> findVoluntaryWithdrawalOf(Invoice invoice) {
        Optional<WithdrawnEnrollmentFacts> ofProgram = invoice.findProgramEnrollmentId().flatMap(withdrawalFacts::findVoluntaryWithdrawalOfProgramEnrollment);
        if (ofProgram.isPresent()) {
            return ofProgram;
        }
        return invoice.findCourseEnrollmentId().flatMap(withdrawalFacts::findVoluntaryWithdrawalOfCourseEnrollment);
    }
}
