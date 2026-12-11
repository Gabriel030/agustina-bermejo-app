package com.red_escuela.backend.demo;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class DemoBillingLedger {

    private static final byte[] RECEIPT_IMAGE = Base64.getDecoder()
            .decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");
    private static final Set<String> COLLECTABLE_STATUSES = Set.of("PENDING", "OVERDUE");

    private final DemoSeedSession session;
    private int receiptSequence;

    DemoBillingLedger(DemoSeedSession session) {
        this.session = session;
    }

    JsonNode invoicesOf(long enrollmentId) {
        return session.api().get(DemoPersona.ADMIN, "/program-enrollments/" + enrollmentId + "/invoices").path("invoices");
    }

    List<JsonNode> collectableInvoices(long enrollmentId, LocalDate issuedUpTo) {
        List<JsonNode> collectable = new ArrayList<>();
        for (JsonNode invoice : invoicesOf(enrollmentId)) {
            boolean issued = !LocalDate.parse(invoice.path("issueDate").asString("2999-01-01")).isAfter(issuedUpTo);
            if (issued && COLLECTABLE_STATUSES.contains(invoice.path("paymentStatus").asString("")) && outstandingOf(invoice).signum() > 0) {
                collectable.add(invoice);
            }
        }
        collectable.sort(Comparator.comparing((JsonNode invoice) -> invoice.path("dueDate").asString("")).thenComparing(invoice -> invoice.get("id").asLong()));
        return collectable;
    }

    BigDecimal outstandingTotal(List<JsonNode> invoices) {
        return invoices.stream().map(DemoBillingLedger::outstandingOf).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static BigDecimal outstandingOf(JsonNode invoice) {
        return new BigDecimal(invoice.path("outstandingAmount").path("amount").asString("0"));
    }

    void payCash(long studentId, BigDecimal amount, String idempotencyKey) {
        if (amount.signum() <= 0) {
            return;
        }
        Map<String, Object> money = money(amount);
        String fingerprint = session.api().post(DemoPersona.ADMIN, "/students/" + studentId + "/cash-payments/preview", Map.of("amount", money))
                .get("previewFingerprint").asString("");
        session.api().post(DemoPersona.ADMIN, "/students/" + studentId + "/cash-payments",
                Map.of("amount", money, "previewFingerprint", fingerprint), Map.of("Idempotency-Key", idempotencyKey));
    }

    long submitReceipt(String username, List<JsonNode> invoices, LocalDate transferDate) {
        BigDecimal amount = outstandingTotal(invoices);
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", new ByteArrayResource(RECEIPT_IMAGE) {
            @Override
            public String getFilename() {
                return "comprobante.png";
            }
        });
        invoices.forEach(invoice -> parts.add("invoiceIds", invoice.get("id").asLong()));
        parts.add("declaredAmount", amount.toPlainString());
        parts.add("currency", "ARS");
        parts.add("transferDate", transferDate.toString());
        parts.add("operationNumber", String.format("OP%08d", ++receiptSequence));
        parts.add("originAccount", "0170099220000067797370");
        parts.add("holderName", "Titular de la cuenta");
        parts.add("bankName", "Banco de la Nación");
        return session.api().postMultipart(username, "/me/bank-transfer-receipts", parts, Map.of("Idempotency-Key", "demo-receipt-" + receiptSequence))
                .get("receiptId").asLong();
    }

    void approveReceipt(long receiptId) {
        session.api().post(DemoPersona.ADMIN, "/bank-transfer-receipts/" + receiptId + "/approve", null);
    }

    void rejectReceipt(long receiptId, String reason) {
        session.api().post(DemoPersona.ADMIN, "/bank-transfer-receipts/" + receiptId + "/reject", Map.of("rejectionReason", reason));
    }

    private static Map<String, Object> money(BigDecimal amount) {
        return Map.of("amount", amount.toPlainString(), "currency", "ARS");
    }
}
