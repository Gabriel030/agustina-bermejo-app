package com.red_escuela.backend.billing.payment.operation;

import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MercadoPagoRefundIT extends AbstractRefundIT {

    private static final LocalDate EARLY_MARCH = LocalDate.of(2027, 3, 1);

    private void gatewayEnabled(boolean enabled) {
        jdbc.update("update payment_gateway_config set mp_enabled = ?", enabled);
    }

    @AfterEach
    void leaveTheGatewayOff() {
        gatewayEnabled(false);
    }

    private long approvedRefundOfAnOnlinePayment(Debtor debtor) throws Exception {
        onlinePayment(debtor, "1000.00", EARLY_MARCH);
        MvcResult result = mockMvc.perform(requestOnBehalf(debtor, staffToken("DIRECTOR"), "400.00")).andExpect(status().isCreated()).andReturn();
        return partIds(bodyOf(result)).getFirst();
    }

    private String completionMethodOfTheOnlyRefund(Debtor debtor) throws Exception {
        MvcResult result = mockMvc.perform(get("/students/{studentId}/refunds", debtor.studentId())
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken("ADMINISTRATIVO"))).andExpect(status().isOk()).andReturn();
        return bodyOf(result).get(0).get("completionMethodType").asString("");
    }

    @Test
    @Tag("D-209")
    @Tag("D-159")
    void theRefundIsSplitFromTheNewestPaymentIncludingTheOnesMadeThroughMercadoPago() throws Exception {
        Debtor debtor = debtor();
        long transfer = transferPayment(debtor, "200000.00", EARLY_MARCH);
        long online = onlinePayment(debtor, "250000.00", EARLY_MARCH.plusDays(3));

        MvcResult result = mockMvc.perform(requestOnBehalf(debtor, staffToken("DIRECTOR"), "300000.00")).andExpect(status().isCreated()).andReturn();

        List<JsonNode> parts = bodyOf(result).get("parts").valueStream().toList();
        assertThat(parts).extracting(part -> part.get("paymentId").asLong()).containsExactly(online, transfer);
        assertThat(parts).extracting(part -> part.get("methodType").asString("")).containsExactly("CARD", "BANK_TRANSFER");
        assertThat(parts).extracting(part -> decimalOf(part.get("amount")).intValue()).containsExactly(250000, 50000);
    }

    @Test
    @Tag("D-257")
    void withTheGatewayOffAnOnlinePaymentIsRefundedAsATransferBecauseTheGatewayIsUnavailable() throws Exception {
        Debtor debtor = debtor();
        long refundId = approvedRefundOfAnOnlinePayment(debtor);
        gatewayEnabled(false);
        assertThat(completionMethodOfTheOnlyRefund(debtor)).isEqualTo("BANK_TRANSFER");

        mockMvc.perform(completion(refundId, staffToken("ADMINISTRATIVO"), "2027-03-09", "TRF-MP", "BANK_TRANSFER")).andExpect(status().isOk());

        assertThat(refundRow(refundId).get("method_type")).isEqualTo("BANK_TRANSFER");
        assertThat(refundRow(refundId).get("completion_reference")).isEqualTo("TRF-MP");
        assertThat(jdbc.queryForObject("select reason from refund_status_change where refund_id = ? and to_status = 'COMPLETED'", String.class, refundId))
                .isEqualTo("pasarela no disponible");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    @Tag("D-257")
    @Tag("D-159")
    void withTheGatewayOnAnOnlinePaymentIsNotRefundedAsATransfer() throws Exception {
        Debtor debtor = debtor();
        long refundId = approvedRefundOfAnOnlinePayment(debtor);
        gatewayEnabled(true);
        assertThat(completionMethodOfTheOnlyRefund(debtor)).isEqualTo("CARD");

        MvcResult result = mockMvc.perform(completion(refundId, staffToken("ADMINISTRATIVO"), "2027-03-09", "TRF-MP", "BANK_TRANSFER")).andReturn();

        assertThat(codeOf(result)).isEqualTo("REFUND_METHOD_MISMATCH");
        assertThat(refundStatus(refundId)).isEqualTo("APPROVED");
    }
}
