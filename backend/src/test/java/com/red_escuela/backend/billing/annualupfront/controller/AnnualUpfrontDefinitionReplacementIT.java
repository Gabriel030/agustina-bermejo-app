package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.identity.entity.Person;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AnnualUpfrontDefinitionReplacementIT extends AbstractAnnualUpfrontRequestIT {
    private static final String TERMS_TEXT = "Términos del pago anual: el alumno abona el año completo en un solo pago y acepta estas condiciones.";

    @AfterEach
    void removePublishedTerms() {
        jdbc.update("delete from annual_upfront_terms_version where version_number > 1");
    }

    private String tokenOf(Person person) {
        return transactionTemplate.execute(status -> jwtService.generateAccessToken(personRepository.findById(person.getId()).orElseThrow()));
    }

    private static Map<String, Object> replacement(String type, int priority) {
        Map<String, Object> calculation = new LinkedHashMap<>();
        calculation.put("type", "PROPORTIONAL");
        calculation.put("ratePercent", 15);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", "Pago anual 15");
        body.put("discountType", type);
        body.put("applicableInvoiceType", "ANNUAL_UPFRONT");
        body.put("calculation", calculation);
        body.put("availableFrom", LocalDate.of(2027, 1, 1).toString());
        body.put("priority", priority);
        return body;
    }

    private ResultActions replace(Long definitionId, String token, Map<String, Object> replacement, String termsText) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("closeReason", "Cambio del porcentaje");
        body.put("replacement", replacement);
        if (termsText != null) {
            body.put("termsText", termsText);
        }
        return mockMvc.perform(post("/discount-definitions/" + definitionId + "/annual-upfront-replacement").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body)));
    }

    private String statusOf(Long definitionId) {
        return jdbc.queryForObject("select status from discount_definition where id = ?", String.class, definitionId);
    }

    @Test
    void directorClosesTheCurrentDefinitionCreatesTheNewOneAndPublishesNewTerms() throws Exception {
        DiscountDefinition current = publishAnnualPromotion();

        String response = replace(current.getId(), tokenOf(director), replacement("ANNUAL_UPFRONT", 1), TERMS_TEXT)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.closed.status").value("CLOSED"))
                .andExpect(jsonPath("$.created.status").value("ACTIVE"))
                .andExpect(jsonPath("$.publishedTermsVersion").isNumber())
                .andReturn().getResponse().getContentAsString();

        JsonNode body = objectMapper.readTree(response);
        createdDefinitionIds.add(body.get("created").get("id").asLong());
        assertThat(statusOf(current.getId())).isEqualTo("CLOSED");
    }

    @Test
    void givenCalculationWithTypeAndRatePercentAndNoCap_whenReplacing_thenAcceptsAndReturnsThatExactShapeWithNullCap() throws Exception {
        DiscountDefinition current = publishAnnualPromotion();

        String response = replace(current.getId(), tokenOf(director), replacement("ANNUAL_UPFRONT", 1), null)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(response).get("created");
        createdDefinitionIds.add(created.get("id").asLong());
        JsonNode calculation = created.get("calculation");
        assertThat(calculation.propertyNames()).containsExactlyInAnyOrder("type", "ratePercent");
        assertThat(calculation.get("type").asString()).isEqualTo("PROPORTIONAL");
        assertThat(calculation.get("ratePercent").decimalValue()).isEqualByComparingTo("15");
        assertThat(created.hasNonNull("capPerInvoice")).isFalse();
    }

    @Test
    void givenExplicitNullCapPerInvoice_whenReplacing_thenAcceptsItAsNoCap() throws Exception {
        DiscountDefinition current = publishAnnualPromotion();
        Map<String, Object> replacement = replacement("ANNUAL_UPFRONT", 1);
        replacement.put("capPerInvoice", null);

        String response = replace(current.getId(), tokenOf(director), replacement, null)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();

        JsonNode created = objectMapper.readTree(response).get("created");
        createdDefinitionIds.add(created.get("id").asLong());
        assertThat(created.hasNonNull("capPerInvoice")).isFalse();
    }

    @Test
    void givenCalculationWithRateInsteadOfRatePercent_whenReplacing_thenRejectsAndKeepsCurrentDefinition() throws Exception {
        DiscountDefinition current = publishAnnualPromotion();
        Map<String, Object> replacement = replacement("ANNUAL_UPFRONT", 1);
        Map<String, Object> legacyCalculation = new LinkedHashMap<>();
        legacyCalculation.put("type", "PROPORTIONAL");
        legacyCalculation.put("rate", 15);
        replacement.put("calculation", legacyCalculation);

        replace(current.getId(), tokenOf(director), replacement, null).andExpect(status().is4xxClientError());

        assertThat(statusOf(current.getId())).isEqualTo("ACTIVE");
    }

    @Test
    void aReplacementThatTheCatalogRejectsLeavesTheCurrentDefinitionOpenAndPublishesNoTerms() throws Exception {
        DiscountDefinition current = publishAnnualPromotion();
        long termsBefore = count("select count(*) from annual_upfront_terms_version");

        replace(current.getId(), tokenOf(director), replacement("ANNUAL_UPFRONT", 0), TERMS_TEXT).andExpect(status().is4xxClientError());

        assertThat(statusOf(current.getId())).isEqualTo("ACTIVE");
        assertThat(count("select count(*) from annual_upfront_terms_version")).isEqualTo(termsBefore);
    }

    @Test
    void aReplacementOfAnotherDiscountTypeAnswers422() throws Exception {
        DiscountDefinition current = publishAnnualPromotion();

        replace(current.getId(), tokenOf(director), replacement("COHORT_PROMOTION", 1), null).andExpect(status().isUnprocessableEntity());

        assertThat(statusOf(current.getId())).isEqualTo("ACTIVE");
    }

    @Test
    void administrativeRoleCannotReplaceTheDefinition() throws Exception {
        DiscountDefinition current = publishAnnualPromotion();
        String token = tokenOf(persistPerson("adr.administrative", "ADMINISTRATIVO"));

        replace(current.getId(), token, replacement("ANNUAL_UPFRONT", 1), null).andExpect(status().isForbidden());
    }
}
