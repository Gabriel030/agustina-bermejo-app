package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.billing.discount.DiscountDraftBuilder;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DiscountDefinitionLectiveYearFilterIT extends AbstractAnnualUpfrontRequestIT {

    private String directorToken() {
        return transactionTemplate.execute(status -> jwtService.generateAccessToken(personRepository.findById(director.getId()).orElseThrow()));
    }

    @Test
    void theLectiveYearFilterKeepsOnlyTheDefinitionsAvailableDuringThatYear() throws Exception {
        DiscountDefinition endsIn2027 = publishAnnualPromotion(DiscountDraftBuilder.annualUpfront().withPercent("10")
                .availableFrom(LocalDate.of(2027, 1, 1)).availableUntil(LocalDate.of(2027, 12, 31)));
        DiscountDefinition startsIn2028 = publishAnnualPromotion(DiscountDraftBuilder.annualUpfront().withPercent("12").availableFrom(LocalDate.of(2028, 1, 1)));
        String token = directorToken();

        mockMvc.perform(get("/discount-definitions?type=ANNUAL_UPFRONT&lectiveYear=2027").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + endsIn2027.getId() + ")]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.id == " + startsIn2028.getId() + ")]", hasSize(0)));
        mockMvc.perform(get("/discount-definitions?type=ANNUAL_UPFRONT&lectiveYear=2028").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + endsIn2027.getId() + ")]", hasSize(0)))
                .andExpect(jsonPath("$[?(@.id == " + startsIn2028.getId() + ")]", hasSize(1)));
    }

    @Test
    void withoutTheLectiveYearFilterBothDefinitionsAreListed() throws Exception {
        DiscountDefinition endsIn2027 = publishAnnualPromotion(DiscountDraftBuilder.annualUpfront().withPercent("10")
                .availableFrom(LocalDate.of(2027, 1, 1)).availableUntil(LocalDate.of(2027, 12, 31)));
        DiscountDefinition startsIn2028 = publishAnnualPromotion(DiscountDraftBuilder.annualUpfront().withPercent("12").availableFrom(LocalDate.of(2028, 1, 1)));

        mockMvc.perform(get("/discount-definitions?type=ANNUAL_UPFRONT").header("Authorization", "Bearer " + directorToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + endsIn2027.getId() + ")]", hasSize(1)))
                .andExpect(jsonPath("$[?(@.id == " + startsIn2028.getId() + ")]", hasSize(1)));
    }
}
