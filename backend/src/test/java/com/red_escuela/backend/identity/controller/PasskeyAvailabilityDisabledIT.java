package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.exception.PasskeyNotAvailableException;
import com.red_escuela.backend.identity.specialist.PasskeyRelyingParty;
import com.red_escuela.backend.shared.exception.ErrorCodeResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class PasskeyAvailabilityDisabledIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasskeyRelyingParty passkeyRelyingParty;

    @Test
    void availabilityIsPublicAndReportsFalseWhenPasskeysAreDisabled() throws Exception {
        mockMvc.perform(get("/auth/passkey/availability"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void relyingPartyIsNotBuiltWhenPasskeysAreDisabled() {
        assertThatThrownBy(passkeyRelyingParty::get).isInstanceOf(PasskeyNotAvailableException.class);
    }

    @Test
    void notAvailableExceptionMapsToItsCatalogCode() {
        assertThat(ErrorCodeResponse.of(new PasskeyNotAvailableException()).code()).isEqualTo("PASSKEY_NOT_AVAILABLE");
    }
}
