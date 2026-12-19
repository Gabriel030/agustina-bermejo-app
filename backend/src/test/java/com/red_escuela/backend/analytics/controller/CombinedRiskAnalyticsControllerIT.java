package com.red_escuela.backend.analytics.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class CombinedRiskAnalyticsControllerIT extends AbstractIntegrationTest {

    private static final String PATH = "/analytics/combined-risk";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    private Map<String, String> tokensByRole;

    @BeforeEach
    void createOneUserPerRole() {
        tokensByRole = transactions.execute(status -> {
            Map<String, String> tokens = new LinkedHashMap<>();
            for (String role : new String[] {"ALUMNO", "DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "DIRECTOR"}) {
                tokens.put(role, jwtService.generateAccessToken(persistPerson(role)));
            }
            return tokens;
        });
    }

    @AfterEach
    void restoreAnalyticsEnabled() {
        jdbc.update("update platform_feature set enabled = true where code = 'ANALYTICS'");
        snapshotHolder.refresh();
    }

    @Test
    void directorReadsCombinedRiskWithEmptyResultForAnUnknownProgram() throws Exception {
        mockMvc.perform(get(PATH).param("programId", "999999").header("Authorization", "Bearer " + tokensByRole.get("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.overdueSignalEvaluated").isBoolean())
                .andExpect(jsonPath("$.insufficientData").value(true));
    }

    @Test
    void administrativePreceptorTeacherAndStudentCannotReadCombinedRisk() throws Exception {
        for (String role : new String[] {"ADMINISTRATIVO", "PRECEPTOR", "DOCENTE", "ALUMNO"}) {
            mockMvc.perform(get(PATH).header("Authorization", "Bearer " + tokensByRole.get(role))).andExpect(status().isForbidden());
        }
    }

    @Test
    void combinedRiskRequiresASession() throws Exception {
        mockMvc.perform(get(PATH)).andExpect(status().isUnauthorized());
    }

    @Test
    void analyticsDisabledAnswersNotFoundEvenForTheDirector() throws Exception {
        jdbc.update("update platform_feature set enabled = false where code = 'ANALYTICS'");
        snapshotHolder.refresh();

        mockMvc.perform(get(PATH).header("Authorization", "Bearer " + tokensByRole.get("DIRECTOR"))).andExpect(status().isNotFound());
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
