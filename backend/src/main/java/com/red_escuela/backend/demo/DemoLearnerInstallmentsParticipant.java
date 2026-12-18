package com.red_escuela.backend.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoLearnerInstallmentsParticipant implements DemoBillingTimelineParticipant {

    private static final String LEARNER = "alumno.demo";
    private static final YearMonth FIRST_MONTH = YearMonth.of(2026, 3);
    private static final YearMonth LAST_PAID_MONTH = YearMonth.of(2026, 8);

    private static final Map<String, String> PRICES_BY_FEE_TYPE = Map.of("MONTHLY_INSTALLMENT", "48000", "ENROLLMENT_FEE", "95000");

    private final DemoSeedSession session;
    private final DemoBillingLedger ledger;
    private Long enrollmentId;

    public DemoLearnerInstallmentsParticipant(DemoSeedSession session) {
        this.session = session;
        this.ledger = new DemoBillingLedger(session);
    }

    @Override
    public void beforeIssuance(YearMonth month) {
        if (!month.equals(FIRST_MONTH)) {
            return;
        }
        JsonNode enrollments = session.api().get(LEARNER, "/me/program-enrollments");
        if (enrollments.isEmpty()) {
            return;
        }
        enrollmentId = enrollments.get(0).get("id").asLong();
        long programId = enrollments.get(0).path("programId").asLong();
        publishInstallmentPrice(programId);
        long optionId = session.api().post(DemoPersona.DIRECTOR, "/programs/" + programId + "/payment-plan-options",
                Map.of("description", "Cuotas mensuales", "cadence", "MONTHLY", "upfrontWindowEnabled", false)).get("id").asLong();
        session.api().post(DemoPersona.ADMIN, "/program-enrollments/" + enrollmentId + "/payment-plan", Map.of("paymentPlanOptionId", optionId));
    }

    private void publishInstallmentPrice(long programId) {
        for (JsonNode price : session.api().get(DemoPersona.DIRECTOR, "/prices?programId=" + programId)) {
            String amount = PRICES_BY_FEE_TYPE.get(price.path("feeType").asString(""));
            if (amount != null) {
                session.api().post(DemoPersona.DIRECTOR, "/prices/" + price.get("priceId").asLong() + "/versions",
                        Map.of("amount", Map.of("amount", amount, "currency", "ARS"), "effectiveFrom", FIRST_MONTH.atDay(1).toString(),
                                "changeReason", "Precio vigente desde el inicio de la cursada"));
            }
        }
    }

    @Override
    public void afterCollections(YearMonth month) {
        if (enrollmentId == null || month.isBefore(FIRST_MONTH) || month.isAfter(LAST_PAID_MONTH)) {
            return;
        }
        Long studentId = DemoPeopleSeedStep.findStudentId(session, LEARNER);
        List<JsonNode> collectable = ledger.collectableInvoices(enrollmentId, month.atEndOfMonth());
        ledger.payCash(studentId, ledger.outstandingTotal(collectable), "demo-learner-installments-" + month);
    }
}
