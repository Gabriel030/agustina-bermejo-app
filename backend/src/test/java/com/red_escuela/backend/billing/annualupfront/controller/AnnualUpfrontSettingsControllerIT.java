package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AnnualUpfrontSettingsControllerIT extends AbstractAnnualUpfrontRequestIT {
    private static final LocalDate VALID_DEADLINE = LocalDate.of(2027, 3, 5);
    private static final LocalDate TOO_LATE_DEADLINE = LocalDate.of(2027, 3, 30);

    private String base() {
        Long termId = jdbc.queryForObject("select term_id from program_year_billing_template where id = ?", Long.class, templateId);
        return "/billing-configuration/ANNUAL_UPFRONT/programs/" + offering.programId() + "/terms/" + termId;
    }

    private String tokenOf(Person person) {
        return transactionTemplate.execute(status -> jwtService.generateAccessToken(personRepository.findById(person.getId()).orElseThrow()));
    }

    private static String body(LocalDate requestDeadline, int paymentDeadlineHours, LocalDate effectiveFrom) {
        return "{\"values\":{\"requestDeadline\":\"" + requestDeadline + "\",\"paymentDeadlineHours\":" + paymentDeadlineHours
                + "},\"effectiveFrom\":\"" + effectiveFrom + "\",\"changeReason\":\"Ajuste de la fecha límite\"}";
    }

    private ResultActions postTo(String path, String token, String json) throws Exception {
        return mockMvc.perform(post(base() + path).header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void directorPublishesANewRequestDeadlineAndItAppearsInTheHistory() throws Exception {
        String token = tokenOf(director);
        LocalDate effectiveFrom = LocalDate.now(MutableClock.INSTANCE).plusDays(1);

        postTo("/changes", token, body(VALID_DEADLINE, 72, effectiveFrom))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.values.requestDeadline").value("2027-03-05"))
                .andExpect(jsonPath("$.values.paymentDeadlineHours").value(72));

        mockMvc.perform(get(base() + "/versions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.values.requestDeadline == '2027-03-05')]", hasSize(1)));
    }

    @Test
    void administrativeRoleCannotChangeTheSettings() throws Exception {
        String token = tokenOf(persistPerson("aus.administrative", "ADMINISTRATIVO"));

        postTo("/changes", token, body(VALID_DEADLINE, 72, LocalDate.now(MutableClock.INSTANCE).plusDays(1))).andExpect(status().isForbidden());
    }

    @Test
    void aDeadlineAfterTheFirstInstallmentDueDateIsRejectedAs400() throws Exception {
        postTo("/changes", tokenOf(director), body(TOO_LATE_DEADLINE, 72, LocalDate.now(MutableClock.INSTANCE).plusDays(1)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_ANNUAL_UPFRONT_SETTINGS"));
    }

    @Test
    void validationOfACoherentChangeAnswers200() throws Exception {
        postTo("/validation", tokenOf(director), body(VALID_DEADLINE, 72, LocalDate.now(MutableClock.INSTANCE).plusDays(1)))
                .andExpect(status().isOk());
    }

    @Test
    void aMissingDeadlineIsRejectedAs400() throws Exception {
        postTo("/changes", tokenOf(director), "{\"values\":{\"paymentDeadlineHours\":72},\"effectiveFrom\":\"2027-03-05\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void directorReadsTheListPriceOfTheInstallmentForTheTerm() throws Exception {
        mockMvc.perform(get(base() + "/list-price").header("Authorization", "Bearer " + tokenOf(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.installmentCount").isNumber())
                .andExpect(jsonPath("$.listAmount.amount").isString())
                .andExpect(jsonPath("$.finalAmount.currency").isString());
    }

    @Test
    void administrativeRoleReadsTheListPrice() throws Exception {
        String token = tokenOf(persistPerson("aus.administrative.price", "ADMINISTRATIVO"));

        mockMvc.perform(get(base() + "/list-price").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void aTermWithoutBillingTemplateAnswers404() throws Exception {
        mockMvc.perform(get("/billing-configuration/ANNUAL_UPFRONT/programs/" + offering.programId() + "/terms/999999/list-price")
                        .header("Authorization", "Bearer " + tokenOf(director)))
                .andExpect(status().isNotFound());
    }

    @Test
    void aTeacherCannotReadOrChangeTheSettings() throws Exception {
        String token = tokenOf(persistPerson("aus.docente", "DOCENTE"));

        mockMvc.perform(get(base() + "/list-price").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        mockMvc.perform(get(base() + "/versions").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
        postTo("/changes", token, body(VALID_DEADLINE, 72, LocalDate.of(2027, 3, 5))).andExpect(status().isForbidden());
    }
}
