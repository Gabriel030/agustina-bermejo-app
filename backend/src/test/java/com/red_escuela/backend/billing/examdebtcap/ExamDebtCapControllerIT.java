package com.red_escuela.backend.billing.examdebtcap;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Tag("D-542")
class ExamDebtCapControllerIT extends AbstractIntegrationTest {

    private static final AtomicLong SEQUENCE = new AtomicLong();

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;

    private Person person(String roleName) {
        String key = "edc" + System.nanoTime() + SEQUENCE.incrementAndGet();
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Persona");
        person.setLastname(key);
        person.setUsername(key);
        person.setEmail(key + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private String bearer(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private ResultActions change(Person actor, String body) throws Exception {
        return mockMvc.perform(put("/exam-debt-cap").header("Authorization", bearer(actor)).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private long auditCount() {
        return jdbc.queryForObject("select count(*) from audit_log where action = 'EXAM_DEBT_CAP_CHANGED'", Long.class);
    }

    @Test
    void capComesDisabledWithZeroInstallmentsByDefault() throws Exception {
        mockMvc.perform(get("/exam-debt-cap").header("Authorization", bearer(person("DIRECTOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.maxOverdueInstallments").value(0))
                .andExpect(jsonPath("$.effective").value(false));
    }

    @Test
    void directorChangesTheCapAndTheChangeIsAuditedWithBeforeAndAfter() throws Exception {
        Person director = person("DIRECTOR");
        long auditBefore = auditCount();

        change(director, "{\"enabled\":true,\"maxOverdueInstallments\":2,\"reason\":\"Acuerdo del consejo\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.maxOverdueInstallments").value(2))
                .andExpect(jsonPath("$.billingMode").value("FULL"))
                .andExpect(jsonPath("$.effective").value(true));

        assertThat(auditCount()).isEqualTo(auditBefore + 1);
        var audit = jdbc.queryForMap("select actor_person_id, before_value, after_value, reason from audit_log where action = 'EXAM_DEBT_CAP_CHANGED' order by id desc limit 1");
        assertThat(audit.get("actor_person_id")).isEqualTo(director.getId());
        assertThat(audit.get("before_value")).isEqualTo("{\"enabled\":false,\"maxOverdueInstallments\":0}");
        assertThat(audit.get("after_value")).isEqualTo("{\"enabled\":true,\"maxOverdueInstallments\":2}");
        assertThat(audit.get("reason")).isEqualTo("Acuerdo del consejo");
        mockMvc.perform(get("/exam-debt-cap").header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.maxOverdueInstallments").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PRECEPTOR", "DOCENTE", "ALUMNO", "ADMINISTRATIVO"})
    void onlyDirectionCanChangeOrReadTheCap(String role) throws Exception {
        Person actor = person(role);
        long auditBefore = auditCount();

        change(actor, "{\"enabled\":true,\"maxOverdueInstallments\":2,\"reason\":\"x\"}").andExpect(status().isForbidden());
        mockMvc.perform(get("/exam-debt-cap").header("Authorization", bearer(actor))).andExpect(status().isForbidden());

        assertThat(auditCount()).isEqualTo(auditBefore);
    }

    @Test
    void changeWithoutReasonOrWithNegativeCapIsRejectedAndNothingIsAudited() throws Exception {
        Person director = person("DIRECTOR");
        long auditBefore = auditCount();

        change(director, "{\"enabled\":true,\"maxOverdueInstallments\":2,\"reason\":\" \"}").andExpect(status().isBadRequest());
        change(director, "{\"enabled\":true,\"maxOverdueInstallments\":-1,\"reason\":\"x\"}").andExpect(status().isBadRequest());
        change(director, "{\"enabled\":true,\"reason\":\"x\"}").andExpect(status().isBadRequest());

        assertThat(auditCount()).isEqualTo(auditBefore);
    }
}
