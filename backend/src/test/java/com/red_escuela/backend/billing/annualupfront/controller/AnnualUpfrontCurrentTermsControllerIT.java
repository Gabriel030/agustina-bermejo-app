package com.red_escuela.backend.billing.annualupfront.controller;

import com.red_escuela.backend.identity.entity.Person;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AnnualUpfrontCurrentTermsControllerIT extends AbstractAnnualUpfrontRequestIT {
    private static final String PATH = "/billing-configuration/ANNUAL_UPFRONT/current-terms";

    private String tokenOf(Person person) {
        return transactionTemplate.execute(status -> jwtService.generateAccessToken(personRepository.findById(person.getId()).orElseThrow()));
    }

    @Test
    void directorReadsTheCurrentVersionWithoutAcceptancesBeforeAnyRequest() throws Exception {
        mockMvc.perform(get(PATH).header("Authorization", "Bearer " + tokenOf(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value("v1"))
                .andExpect(jsonPath("$.acceptedCount").value(0));
    }

    @Test
    void aRequestAcceptingTheCurrentVersionCountsOneAcceptance() throws Exception {
        publishAnnualPromotion();
        request(true, "v1", 201);

        mockMvc.perform(get(PATH).header("Authorization", "Bearer " + tokenOf(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acceptedCount").value(1));
    }

    @Test
    void aTeacherCannotReadTheCurrentTermsAudit() throws Exception {
        String token = tokenOf(persistPerson("act.docente", "DOCENTE"));

        mockMvc.perform(get(PATH).header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
    }
}
