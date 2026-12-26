package com.red_escuela.backend.security;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class UndoAccountCreditAllocationEndpointIT extends AuthorizationMatrixSupport {

    private ResultActions undo(MatrixRole role, long allocationId, String reason) throws Exception {
        return mockMvc.perform(post("/students/1/current-account/allocations/" + allocationId + "/undo").header("Authorization", "Bearer " + fixtures.tokenFor(role))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + reason + "\"}"));
    }

    @ParameterizedTest
    @CsvSource({"SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR", "DOCENTE", "ALUMNO"})
    void onlyTheDirectorCanUndoAnAllocation(MatrixRole role) throws Exception {
        undo(role, 999_999_999L, "Imputada a la factura equivocada").andExpect(status().isForbidden());
    }

    @Test
    void theDirectorGetsNotFoundForAnAllocationThatDoesNotExist() throws Exception {
        undo(MatrixRole.DIRECTOR, 999_999_999L, "Imputada a la factura equivocada").andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PAYMENT_ALLOCATION_NOT_FOUND"));
    }

    @Test
    void theDirectorMustGiveAReason() throws Exception {
        undo(MatrixRole.DIRECTOR, 999_999_999L, " ").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("PAYMENT_REJECTION_REASON_REQUIRED"));
    }

    @ParameterizedTest
    @CsvSource({"DIRECTOR", "ADMINISTRATIVO"})
    void directorAndAdministrativeCanListAStudentsAllocations(MatrixRole role) throws Exception {
        mockMvc.perform(get("/students/1/current-account/allocations").header("Authorization", "Bearer " + fixtures.tokenFor(role))).andExpect(status().isOk())
                .andExpect(jsonPath("$.allocations").isArray());
    }

    @ParameterizedTest
    @CsvSource({"DOCENTE", "ALUMNO"})
    void teachersAndStudentsCannotListAStudentsAllocations(MatrixRole role) throws Exception {
        mockMvc.perform(get("/students/1/current-account/allocations").header("Authorization", "Bearer " + fixtures.tokenFor(role))).andExpect(status().isForbidden());
    }
}
