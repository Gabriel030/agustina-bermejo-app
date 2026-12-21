package com.red_escuela.backend.billing.run.service;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceLine;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceEnrollmentType;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItem;
import com.red_escuela.backend.billing.run.dto.MonthlyInvoiceRunItemDetails;
import com.red_escuela.backend.billing.run.repository.DraftInvoiceLineRepository;
import com.red_escuela.backend.enrollment.api.EnrollmentHeader;
import com.red_escuela.backend.enrollment.api.EnrollmentHeaderFinder;
import com.red_escuela.backend.identity.api.PersonContactFinder;
import com.red_escuela.backend.identity.api.PersonContactSummary;
import com.red_escuela.backend.identity.api.PersonIdentityFinder;
import com.red_escuela.backend.identity.api.PersonIdentityView;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class MonthlyInvoiceRunItemDetailsResolver {
    private final EnrollmentHeaderFinder enrollmentHeaders;
    private final PersonContactFinder personContacts;
    private final PersonIdentityFinder personIdentities;
    private final DraftInvoiceLineRepository lineRepository;

    public MonthlyInvoiceRunItemDetailsResolver(EnrollmentHeaderFinder enrollmentHeaders, PersonContactFinder personContacts, PersonIdentityFinder personIdentities, DraftInvoiceLineRepository lineRepository) {
        this.enrollmentHeaders = enrollmentHeaders;
        this.personContacts = personContacts;
        this.personIdentities = personIdentities;
        this.lineRepository = lineRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, MonthlyInvoiceRunItemDetails> resolveByItemId(Collection<MonthlyInvoiceRunItem> items) {
        if (items.isEmpty()) {
            return Map.of();
        }
        Map<Long, EnrollmentHeader> programHeaders = enrollmentHeaders.findProgramEnrollmentHeadersById(enrollmentIdsOf(items, MonthlyInvoiceEnrollmentType.PROGRAM));
        Map<Long, EnrollmentHeader> courseHeaders = enrollmentHeaders.findCourseEnrollmentHeadersById(enrollmentIdsOf(items, MonthlyInvoiceEnrollmentType.COURSE));
        Set<Long> studentIds = Stream.concat(programHeaders.values().stream(), courseHeaders.values().stream())
                .map(EnrollmentHeader::studentId).collect(Collectors.toSet());
        Map<Long, PersonIdentityView> identities = personIdentities.findByStudentIds(studentIds);
        Map<Long, PersonContactSummary> contacts = personContacts.findContactSummariesByPersonIdIn(identities.values().stream().map(PersonIdentityView::personId).toList());
        List<Long> invoiceIds = items.stream().flatMap(item -> Optional.ofNullable(item.getInvoiceIds()).orElse(List.of()).stream()).distinct().toList();
        List<InvoiceLine> lines = invoiceIds.isEmpty() ? List.of() : lineRepository.findEnrollmentLinesOfInvoices(invoiceIds);
        Map<Long, MonthlyInvoiceRunItemDetails> details = new HashMap<>();
        for (MonthlyInvoiceRunItem item : items) {
            boolean isProgram = item.getEnrollmentType() == MonthlyInvoiceEnrollmentType.PROGRAM;
            EnrollmentHeader header = (isProgram ? programHeaders : courseHeaders).get(item.getEnrollmentId());
            PersonIdentityView identity = header == null ? null : identities.get(header.studentId());
            PersonContactSummary contact = identity == null ? null : contacts.get(identity.personId());
            List<InvoiceLine> itemLines = linesOf(item, isProgram, lines);
            details.put(item.getId(), new MonthlyInvoiceRunItemDetails(identity == null ? null : identity.fullName(), contact == null ? null : contact.email(),
                    feeTypeOf(itemLines), amountOf(itemLines)));
        }
        return details;
    }

    private static Set<Long> enrollmentIdsOf(Collection<MonthlyInvoiceRunItem> items, MonthlyInvoiceEnrollmentType type) {
        return items.stream().filter(item -> item.getEnrollmentType() == type).map(MonthlyInvoiceRunItem::getEnrollmentId).collect(Collectors.toSet());
    }

    private static List<InvoiceLine> linesOf(MonthlyInvoiceRunItem item, boolean isProgram, List<InvoiceLine> lines) {
        Set<Long> itemInvoiceIds = Set.copyOf(Optional.ofNullable(item.getInvoiceIds()).orElse(List.of()));
        return lines.stream()
                .filter(line -> itemInvoiceIds.contains(line.getInvoice().getId()))
                .filter(line -> item.getEnrollmentId().equals(isProgram ? line.getProgramEnrollmentId() : line.getCourseEnrollmentId()))
                .toList();
    }

    private static FeeType feeTypeOf(List<InvoiceLine> lines) {
        return lines.stream().map(InvoiceLine::getFeeType).min(Comparator.naturalOrder()).orElse(null);
    }

    private static Money amountOf(List<InvoiceLine> lines) {
        return lines.stream().map(line -> line.calculateNetAmount().value()).reduce(Money::plus).orElse(null);
    }
}
