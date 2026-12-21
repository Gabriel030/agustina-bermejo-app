package com.red_escuela.backend.billing.reporting.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountStatementControllerIT extends AbstractMonthlyMetricsIT {

    private static final List<String> PATHS = List.of("/billing/account-statements", "/billing/account-statements/summary");

    @Test
    void directorAndAdministrativeReadBothEndpointsWhileTeachingAndStudentRolesAreForbidden() throws Exception {
        String administrative = newStaff("ADMINISTRATIVO").token();
        String teacher = newStaff("DOCENTE").token();
        String preceptor = newStaff("PRECEPTOR").token();
        String student = newStaff("ALUMNO").token();

        for (String path : PATHS) {
            mockMvc.perform(get(path).header("Authorization", "Bearer " + directorToken)).andExpect(status().isOk());
            mockMvc.perform(get(path).header("Authorization", "Bearer " + administrative)).andExpect(status().isOk());
            for (String forbidden : List.of(teacher, preceptor, student)) {
                mockMvc.perform(get(path).header("Authorization", "Bearer " + forbidden)).andExpect(status().isForbidden());
            }
            mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void listingReturnsThePageShapeWithDefaults() throws Exception {
        mockMvc.perform(get("/billing/account-statements").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.counts.all").isNumber())
                .andExpect(jsonPath("$.careers").isArray());
    }

    @Test
    void invalidEnumValuesAreRejectedWithTheStandardBadRequest() throws Exception {
        for (String query : List.of("status=NOPE", "sortBy=NOPE", "sortDir=UP")) {
            mockMvc.perform(get("/billing/account-statements?" + query).header("Authorization", "Bearer " + directorToken))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void summaryReturnsTheMonthAndAlwaysIncludesArs() throws Exception {
        mockMvc.perform(get("/billing/account-statements/summary").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").isString())
                .andExpect(jsonPath("$.collected[0].amount.currency").value("ARS"))
                .andExpect(jsonPath("$.overdueDebt[0].currency").value("ARS"))
                .andExpect(jsonPath("$.blockedStudents").isNumber());
    }
}
