package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.enrollment.api.EnrollmentNameFinder;
import com.red_escuela.backend.billing.dto.BankTransferReceiptResponse;
import com.red_escuela.backend.billing.invoice.dto.ReceiptUploader;
import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.dto.ReceiptInvoiceSummary;
import com.red_escuela.backend.billing.invoice.dto.ReceiptReviewDetail;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.operation.ReceiptInvoiceIdsLookup;
import com.red_escuela.backend.billing.operation.ReceiptReviewFacts;
import com.red_escuela.backend.billing.operation.ReceiptReviewFactsLookup;
import com.red_escuela.backend.billing.operation.ReceiptSelectedInvoice;
import com.red_escuela.backend.identity.api.PersonRoleNamesFinder;
import com.red_escuela.backend.identity.api.PersonIdentityFinder;
import com.red_escuela.backend.identity.api.PersonIdentityView;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class BankTransferReceiptResponseAssembler {

    private final EnrollmentNameFinder enrollmentNames;
    private final InvoiceRepository invoiceRepository;
    private final ReceiptInvoiceIdsLookup receiptInvoiceIds;
    private final ReceiptReviewFactsLookup receiptReviewFacts;
    private final PersonRoleNamesFinder personRoles;
    private final PersonIdentityFinder personIdentities;
    private final PersonNameFinder personNames;

    public BankTransferReceiptResponseAssembler(EnrollmentNameFinder enrollmentNames, InvoiceRepository invoiceRepository, ReceiptInvoiceIdsLookup receiptInvoiceIds,
                                                ReceiptReviewFactsLookup receiptReviewFacts, PersonRoleNamesFinder personRoles,
                                                PersonIdentityFinder personIdentities, PersonNameFinder personNames) {
        this.personIdentities = personIdentities;
        this.personNames = personNames;
        this.personRoles = personRoles;
        this.enrollmentNames = enrollmentNames;
        this.invoiceRepository = invoiceRepository;
        this.receiptInvoiceIds = receiptInvoiceIds;
        this.receiptReviewFacts = receiptReviewFacts;
    }

    @Transactional(readOnly = true)
    public BankTransferReceiptResponse assembleBankTransferReceiptResponse(BankTransferReceipt receipt) {
        return assemble(receipt, invoiceIdsByPaymentId(List.of(receipt)), null, peopleByReceiptId(List.of(receipt), false), productNamesByInvoiceId(List.of(receipt)));
    }

    @Transactional(readOnly = true)
    public List<BankTransferReceiptResponse> assembleOwnReceiptResponses(List<BankTransferReceipt> receipts) {
        Map<Long, List<Long>> invoiceIdsByPaymentId = invoiceIdsByPaymentId(receipts);
        Map<Long, ReceiptReviewFacts> factsByReceiptId = receiptReviewFacts.findFactsByReceiptId(receipts.stream().map(BankTransferReceipt::getId).toList());
        Map<Long, List<ReceiptSelectedInvoice>> selectionsByPaymentId = receiptInvoiceIds.findSelectedInvoicesByPaymentId(paymentIdsOf(receipts));
        Map<Long, Invoice> invoicesById = invoicesById(receipts, selectionsByPaymentId);
        Map<Long, ReceiptPeople> peopleByReceiptId = peopleByReceiptId(receipts, false);
        Map<Long, String> productNames = productNamesByInvoiceId(receipts);
        return receipts.stream().map(receipt -> assemble(receipt, invoiceIdsByPaymentId,
                ownDetail(reviewDetail(receipt, factsByReceiptId.get(receipt.getId()), selectionsByPaymentId, invoicesById)), peopleByReceiptId, productNames).withoutReviewAlertState()).toList();
    }

    private ReceiptReviewDetail ownDetail(ReceiptReviewDetail full) {
        return new ReceiptReviewDetail(full.declaredAmount(), full.transferDate(), full.operationNumber(), null, null, full.invoices(), null, null);
    }

    @Transactional(readOnly = true)
    public BankTransferReceiptResponse assembleReviewerReceiptResponse(BankTransferReceipt receipt) {
        return assembleReviewerReceiptResponses(List.of(receipt)).get(0);
    }

    @Transactional(readOnly = true)
    public List<BankTransferReceiptResponse> assembleReviewerReceiptResponses(List<BankTransferReceipt> receipts) {
        Map<Long, List<Long>> invoiceIdsByPaymentId = invoiceIdsByPaymentId(receipts);
        Map<Long, ReceiptReviewFacts> factsByReceiptId = receiptReviewFacts.findFactsByReceiptId(receipts.stream().map(BankTransferReceipt::getId).toList());
        Map<Long, List<ReceiptSelectedInvoice>> selectionsByPaymentId = receiptInvoiceIds.findSelectedInvoicesByPaymentId(paymentIdsOf(receipts));
        Map<Long, Invoice> invoicesById = invoicesById(receipts, selectionsByPaymentId);
        Map<Long, ReceiptPeople> peopleByReceiptId = peopleByReceiptId(receipts, true);
        Map<Long, String> productNames = productNamesByInvoiceId(receipts);
        return receipts.stream().map(receipt -> assemble(receipt, invoiceIdsByPaymentId,
                reviewDetail(receipt, factsByReceiptId.get(receipt.getId()), selectionsByPaymentId, invoicesById), peopleByReceiptId, productNames)).toList();
    }

    private ReceiptReviewDetail reviewDetail(BankTransferReceipt receipt, ReceiptReviewFacts facts, Map<Long, List<ReceiptSelectedInvoice>> selectionsByPaymentId,
                                             Map<Long, Invoice> invoicesById) {
        List<ReceiptSelectedInvoice> legacySelection = List.of(new ReceiptSelectedInvoice(receipt.getInvoice().getId(), null));
        List<ReceiptSelectedInvoice> selections = receipt.getPaymentId() == null ? legacySelection
                : selectionsByPaymentId.getOrDefault(receipt.getPaymentId(), legacySelection);
        List<ReceiptInvoiceSummary> invoices = selections.stream().map(selection -> invoiceSummary(selection, invoicesById.get(selection.invoiceId()))).toList();
        if (facts == null) {
            return new ReceiptReviewDetail(null, null, null, null, null, invoices, null, null);
        }
        return new ReceiptReviewDetail(facts.declaredAmount(), facts.transferDate(), facts.operationNumber(), facts.originAccount(), facts.holderName(),
                invoices, facts.pendingBusinessDays(), facts.reviewAlertSentAt());
    }

    private ReceiptInvoiceSummary invoiceSummary(ReceiptSelectedInvoice selection, Invoice invoice) {
        Money outstandingAtSubmission = selection.outstandingAtSelection() == null ? null : selection.outstandingAtSelection().value();
        return new ReceiptInvoiceSummary(invoice.getId(), invoice.getPrimaryLine().getPeriod().toString(), invoice.getPrimaryLine().getFeeType().name(),
                invoice.getAmounts().total().value(), outstandingAtSubmission);
    }

    private Map<Long, Invoice> invoicesById(List<BankTransferReceipt> receipts, Map<Long, List<ReceiptSelectedInvoice>> selectionsByPaymentId) {
        Map<Long, Invoice> invoicesById = new HashMap<>();
        receipts.forEach(receipt -> invoicesById.put(receipt.getInvoice().getId(), receipt.getInvoice()));
        List<Long> missingIds = selectionsByPaymentId.values().stream().flatMap(Collection::stream).map(ReceiptSelectedInvoice::invoiceId)
                .filter(id -> !invoicesById.containsKey(id)).distinct().toList();
        if (!missingIds.isEmpty()) {
            invoiceRepository.findByIdIn(missingIds).forEach(invoice -> invoicesById.put(invoice.getId(), invoice));
        }
        return invoicesById;
    }

    private List<Long> paymentIdsOf(List<BankTransferReceipt> receipts) {
        return receipts.stream().map(BankTransferReceipt::getPaymentId).filter(Objects::nonNull).distinct().toList();
    }

    private Map<Long, List<Long>> invoiceIdsByPaymentId(List<BankTransferReceipt> receipts) {
        return receiptInvoiceIds.findInvoiceIdsByPaymentId(paymentIdsOf(receipts));
    }

    private BankTransferReceiptResponse assemble(BankTransferReceipt receipt, Map<Long, List<Long>> invoiceIdsByPaymentId, ReceiptReviewDetail detail,
                                                  Map<Long, ReceiptPeople> peopleByReceiptId,
                                                  Map<Long, String> productNamesByInvoiceId) {
        Invoice invoice = receipt.getInvoice();
        List<Long> invoiceIds = receipt.getPaymentId() == null ? List.of(invoice.getId()) : invoiceIdsByPaymentId.getOrDefault(receipt.getPaymentId(), List.of(invoice.getId()));
        ReceiptPeople people = peopleByReceiptId.get(receipt.getId());
        return BankTransferReceiptResponse.from(receipt, people.payer(), productNamesByInvoiceId.get(invoice.getId()), invoiceIds, detail, people.uploader());
    }

    private Map<Long, String> productNamesByInvoiceId(List<BankTransferReceipt> receipts) {
        List<Invoice> invoices = receipts.stream().map(BankTransferReceipt::getInvoice).toList();
        Map<Long, String> courseNames = enrollmentNames.findCourseNamesByCourseEnrollmentId(invoices.stream()
                .flatMap(invoice -> invoice.findCourseEnrollmentId().stream()).distinct().toList());
        Map<Long, String> programNames = enrollmentNames.findProgramNamesByProgramEnrollmentId(invoices.stream()
                .flatMap(invoice -> invoice.findProgramEnrollmentId().stream()).distinct().toList());
        Map<Long, String> productNames = new HashMap<>();
        invoices.forEach(invoice -> invoice.findCourseEnrollmentId().map(courseNames::get)
                .or(() -> invoice.findProgramEnrollmentId().map(programNames::get))
                .ifPresent(name -> productNames.put(invoice.getId(), name)));
        return productNames;
    }

    private Map<Long, ReceiptPeople> peopleByReceiptId(List<BankTransferReceipt> receipts, boolean withUploaders) {
        Map<Long, Long> ownerStudentIdByInvoiceId = new HashMap<>();
        receipts.forEach(receipt -> invoiceRepository.findOwnerStudentIdByInvoiceId(receipt.getInvoice().getId())
                .ifPresent(studentId -> ownerStudentIdByInvoiceId.put(receipt.getInvoice().getId(), studentId)));
        Map<Long, PersonIdentityView> payersByStudentId = personIdentities.findByStudentIds(ownerStudentIdByInvoiceId.values().stream().distinct().toList());
        List<Long> uploaderIds = withUploaders ? receipts.stream().map(BankTransferReceipt::getUploadedByPersonId).filter(Objects::nonNull).distinct().toList() : List.of();
        Map<Long, String> uploaderNames = personNames.findFullNamesByPersonId(uploaderIds);
        Map<Long, List<String>> uploaderRoles = uploaderIds.isEmpty() ? Map.of() : personRoles.findRoleNamesByPersonId(uploaderIds);
        Map<Long, ReceiptPeople> peopleByReceiptId = new HashMap<>();
        receipts.forEach(receipt -> {
            PersonIdentityView payer = payersByStudentId.get(ownerStudentIdByInvoiceId.get(receipt.getInvoice().getId()));
            Long uploaderId = withUploaders ? receipt.getUploadedByPersonId() : null;
            ReceiptUploader uploader = uploaderId == null ? null
                    : ReceiptUploader.of(uploaderId, uploaderNames.get(uploaderId), payer == null ? null : payer.personId(), uploaderRoles.getOrDefault(uploaderId, List.of()));
            peopleByReceiptId.put(receipt.getId(), new ReceiptPeople(payer, uploader));
        });
        return peopleByReceiptId;
    }

    private record ReceiptPeople(PersonIdentityView payer, ReceiptUploader uploader) {
    }
}
