package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class UiStateControllerIT extends AbstractIntegrationTest {

    private static final String KEY = "onboarding.primeros-pasos";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RoleRepository roleRepository;

    private Person firstPerson;
    private Person secondPerson;
    private String firstToken;
    private String secondToken;

    @BeforeEach
    void createPeople() {
        transactions.executeWithoutResult(status -> {
            firstPerson = persistPerson();
            secondPerson = persistPerson();
        });
        firstToken = jwtService.generateAccessToken(firstPerson);
        secondToken = jwtService.generateAccessToken(secondPerson);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from user_ui_state where person_id in (?, ?)", firstPerson.getId(), secondPerson.getId());
    }

    @Test
    void putThenGetReturnsTheStoredValue() throws Exception {
        putValue(firstToken, KEY, "{\"value\":{\"seen\":true}}").andExpect(status().isOk())
                .andExpect(jsonPath("$.key").value(KEY))
                .andExpect(jsonPath("$.value.seen").value(true));

        mockMvc.perform(get("/me/ui-state/" + KEY).header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.value.seen").value(true))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty());
    }

    @Test
    void secondPutReplacesTheValueWithoutDuplicatingTheRow() throws Exception {
        putValue(firstToken, KEY, "{\"value\":{\"seen\":false}}").andExpect(status().isOk());
        putValue(firstToken, KEY, "{\"value\":{\"seen\":true}}").andExpect(status().isOk());

        assertThat(rowsOf(firstPerson)).isEqualTo(1);
        mockMvc.perform(get("/me/ui-state/" + KEY).header("Authorization", "Bearer " + firstToken))
                .andExpect(jsonPath("$.value.seen").value(true));
    }

    @Test
    void anotherPersonDoesNotSeeTheValueAndKeepsHisOwn() throws Exception {
        putValue(firstToken, KEY, "{\"value\":{\"owner\":\"first\"}}").andExpect(status().isOk());

        mockMvc.perform(get("/me/ui-state/" + KEY).header("Authorization", "Bearer " + secondToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("UI_STATE_NOT_FOUND"));

        putValue(secondToken, KEY, "{\"value\":{\"owner\":\"second\"}}").andExpect(status().isOk());
        mockMvc.perform(get("/me/ui-state/" + KEY).header("Authorization", "Bearer " + firstToken))
                .andExpect(jsonPath("$.value.owner").value("first"));
        mockMvc.perform(get("/me/ui-state/" + KEY).header("Authorization", "Bearer " + secondToken))
                .andExpect(jsonPath("$.value.owner").value("second"));
    }

    @Test
    void getOfAMissingKeyIsNotFound() throws Exception {
        mockMvc.perform(get("/me/ui-state/missing.key").header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("UI_STATE_NOT_FOUND"));
    }

    @Test
    void invalidKeysAreRejectedAndNothingIsStored() throws Exception {
        for (String key : new String[]{"UPPER", "with_underscore", "bad!key", "a".repeat(65)}) {
            putValue(firstToken, key, "{\"value\":{}}").andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_UI_STATE_KEY"));
        }
        mockMvc.perform(get("/me/ui-state/UPPER").header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isBadRequest());
        assertThat(rowsOf(firstPerson)).isZero();
    }

    @Test
    void keyOfExactlyTheMaximumLengthIsAccepted() throws Exception {
        putValue(firstToken, "a".repeat(64), "{\"value\":{}}").andExpect(status().isOk());
    }

    @Test
    void valueAboveTheMaximumSizeIsRejected() throws Exception {
        String oversized = "{\"value\":{\"blob\":\"" + "x".repeat(5000) + "\"}}";
        putValue(firstToken, KEY, oversized).andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("UI_STATE_VALUE_TOO_LARGE"));
        assertThat(rowsOf(firstPerson)).isZero();
    }

    @Test
    void valueRightAtTheMaximumSizeIsAccepted() throws Exception {
        int overhead = "{\"b\":\"\"}".length();
        String exact = "{\"value\":{\"b\":\"" + "x".repeat(4096 - overhead) + "\"}}";
        putValue(firstToken, KEY, exact).andExpect(status().isOk());
        putValue(firstToken, KEY, exact.replace("\"b\":\"", "\"b\":\"x")).andExpect(status().isPayloadTooLarge());
    }

    @Test
    void missingValueIsRejected() throws Exception {
        putValue(firstToken, KEY, "{}").andExpect(status().isBadRequest());
    }

    @Test
    void requestsWithoutSessionAreUnauthorized() throws Exception {
        mockMvc.perform(get("/me/ui-state/" + KEY)).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/me/ui-state/" + KEY).contentType(MediaType.APPLICATION_JSON).content("{\"value\":{}}"))
                .andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions putValue(String token, String key, String body) throws Exception {
        return mockMvc.perform(put("/me/ui-state/" + key).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private int rowsOf(Person person) {
        return jdbc.queryForObject("select count(*) from user_ui_state where person_id = ?", Integer.class, person.getId());
    }

    private Person persistPerson() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setName("Persona");
        person.setLastname(suffix);
        person.setDni(suffix.substring(0, 12));
        person.setUsername("uistate." + suffix);
        person.setEmail("uistate." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName("DIRECTOR").orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
