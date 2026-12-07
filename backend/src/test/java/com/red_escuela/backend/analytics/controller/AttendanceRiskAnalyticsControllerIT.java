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
class AttendanceRiskAnalyticsControllerIT extends AbstractIntegrationTest {

    private static final String LIST_PATH = "/analytics/attendance-risk";
    private static final String COUNT_PATH = "/analytics/attendance-risk/count";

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
    void directorAdministrativeAndPreceptorReadAttendanceRisk() throws Exception {
        for (String role : new String[] {"DIRECTOR", "ADMINISTRATIVO", "PRECEPTOR"}) {
            mockMvc.perform(get(LIST_PATH).header("Authorization", "Bearer " + tokensByRole.get(role)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items").isArray())
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.totalElements").isNumber());
            mockMvc.perform(get(COUNT_PATH).header("Authorization", "Bearer " + tokensByRole.get(role)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nearLimit").isNumber())
                    .andExpect(jsonPath("$.free").isNumber())
                    .andExpect(jsonPath("$.total").isNumber());
        }
    }

    @Test
    void statusFilterIsAcceptedAndAnUnknownStatusIsRejected() throws Exception {
        String token = "Bearer " + tokensByRole.get("DIRECTOR");
        for (String path : new String[] {LIST_PATH, COUNT_PATH}) {
            mockMvc.perform(get(path).param("status", "FREE").header("Authorization", token)).andExpect(status().isOk());
            mockMvc.perform(get(path).param("status", "NEAR_LIMIT").header("Authorization", token)).andExpect(status().isOk());
            mockMvc.perform(get(path).param("status", "NONE").header("Authorization", token)).andExpect(status().isBadRequest());
        }
    }

    @Test
    void studentAndTeacherCannotReadAttendanceRisk() throws Exception {
        for (String role : new String[] {"ALUMNO", "DOCENTE"}) {
            mockMvc.perform(get(LIST_PATH).header("Authorization", "Bearer " + tokensByRole.get(role))).andExpect(status().isForbidden());
            mockMvc.perform(get(COUNT_PATH).header("Authorization", "Bearer " + tokensByRole.get(role))).andExpect(status().isForbidden());
        }
    }

    @Test
    void attendanceRiskRequiresASession() throws Exception {
        mockMvc.perform(get(LIST_PATH)).andExpect(status().isUnauthorized());
    }

    @Test
    void analyticsDisabledAnswersNotFoundEvenForTheDirector() throws Exception {
        jdbc.update("update platform_feature set enabled = false where code = 'ANALYTICS'");
        snapshotHolder.refresh();

        mockMvc.perform(get(LIST_PATH).header("Authorization", "Bearer " + tokensByRole.get("DIRECTOR"))).andExpect(status().isNotFound());
        mockMvc.perform(get(COUNT_PATH).header("Authorization", "Bearer " + tokensByRole.get("DIRECTOR"))).andExpect(status().isNotFound());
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
