package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.billing.invariant.BillingInvariantChecker;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@AutoConfigureMockMvc
@Tag("D-442")
@Tag("D-155")
class AnnualUpfrontConcurrencyIT extends AbstractAnnualUpfrontRequestIT {

    private int send(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request).andReturn().getResponse().getStatus();
    }

    private List<Integer> raceTwoRequests(Callable<Integer> first, Callable<Integer> second) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> futures = new ArrayList<>();
            for (Callable<Integer> attempt : List.of(first, second)) {
                futures.add(executor.submit(() -> {
                    start.await(30, TimeUnit.SECONDS);
                    return attempt.call();
                }));
            }
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(60, TimeUnit.SECONDS));
            }
            Collections.sort(statuses);
            return statuses;
        } finally {
            executor.shutdownNow();
        }
    }

    private MockHttpServletRequestBuilder requestTheYear(String token) {
        return post("/me/program-enrollments/" + learner.programEnrollmentId() + "/annual-upfront-requests").header("Authorization", "Bearer " + token)
                .header("Idempotency-Key", UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"termsAccepted\":true,\"termsVersion\":\"v1\"}");
    }

    private MockHttpServletRequestBuilder payInCash(JsonNode requested, String token) {
        return post("/students/" + learner.studentId() + "/annual-upfront-requests/" + requested.get("id").asLong() + "/cash-payment")
                .header("Authorization", "Bearer " + token).header("Idempotency-Key", UUID.randomUUID().toString()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":{\"amount\":" + requested.get("total").get("amount").asString("") + ",\"currency\":\"ARS\"},\"receiptNumber\":\"R-1\"}");
    }

    @Test
    void twoSimultaneousAnnualRequestsForTheSameEnrollmentAndYearLeaveASingleRequestAndInvoice() throws Exception {
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        String token = studentToken();

        List<Integer> statuses = raceTwoRequests(() -> send(requestTheYear(token)), () -> send(requestTheYear(token)));

        assertThat(statuses).containsExactly(201, 409);
        assertThat(count("select count(*) from annual_upfront_request where program_enrollment_id = " + learner.programEnrollmentId())).isEqualTo(1);
        assertThat(count("select count(*) from invoice where id in (select invoice_id from annual_upfront_request where program_enrollment_id = "
                + learner.programEnrollmentId() + ")")).isEqualTo(1);
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void twoSimultaneousCashPaymentsForTheSameAnnualRequestChargeTheYearOnlyOnce() throws Exception {
        BillingInvariantChecker invariants = BillingInvariantChecker.startingNow(jdbc);
        JsonNode requested = objectMapper.readTree(request(true, "v1", 201).getResponse().getContentAsString());
        Long invoiceId = requested.get("invoiceId").asLong();
        String director = jwtService.generateAccessToken(this.director);
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2027, 3, 3, 11, 0));

        List<Integer> statuses = raceTwoRequests(() -> send(payInCash(requested, director)), () -> send(payInCash(requested, director)));

        assertThat(statuses).containsExactly(201, 409);
        assertThat(jdbc.queryForObject("select status from annual_upfront_request where id = ?", String.class, requested.get("id").asLong())).isEqualTo("CONFIRMED");
        assertThat(count("select count(*) from payment where gateway = 'MANUAL' and student_current_account_id = (select student_current_account_id from invoice where id = " + invoiceId + ")"))
                .isEqualTo(1);
        assertThat(count("select count(*) from current_account_entry where invoice_id = " + invoiceId + " and entry_type = 'INVOICE_ISSUED'")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select unallocated_credit_amount from student_current_account where id = (select student_current_account_id from invoice where id = ?)",
                java.math.BigDecimal.class, invoiceId)).isEqualByComparingTo("0");
        invariants.assertAllBillingInvariantsHold();
    }
}
