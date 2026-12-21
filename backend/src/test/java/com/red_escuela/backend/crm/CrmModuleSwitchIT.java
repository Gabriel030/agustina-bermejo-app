package com.red_escuela.backend.crm;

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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class CrmModuleSwitchIT extends AbstractIntegrationTest {

    private static final String[] CRM_ENDPOINTS = {
        "/prospects/summary",
        "/prospects/facets",
        "/prospects/assignable-staff",
        "/prospect-contacts",
        "/prospect-contacts/facets",
        "/prospect-tasks/mine",
        "/discount-budgets/facets",
        "/collection-cases/facets"
    };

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

    private String directorToken;

    @BeforeEach
    void createDirector() {
        directorToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("DIRECTOR")));
    }

    @AfterEach
    void restoreCrmEnabled() {
        jdbc.update("update platform_feature set enabled = true where code = 'CRM'");
        snapshotHolder.refresh();
    }

    private void switchCrm(boolean enabled) {
        jdbc.update("update platform_feature set enabled = ? where code = 'CRM'", enabled);
        snapshotHolder.refresh();
    }

    @Test
    void crmIsSeededAsEnabledSoExistingInstitutesKeepWorking() {
        Boolean enabled = jdbc.queryForObject("select enabled from platform_feature where code = 'CRM'", Boolean.class);

        assertThat(enabled).isTrue();
    }

    private int statusOf(String path) throws Exception {
        return mockMvc.perform(get(path).header("Authorization", "Bearer " + directorToken)).andReturn().getResponse().getStatus();
    }

    @Test
    void withTheModuleOnNoCrmEndpointAnswersNotFound() throws Exception {
        for (String path : CRM_ENDPOINTS) {
            assertThat(statusOf(path)).as(path).isNotEqualTo(404);
        }
    }

    @Test
    void withTheModuleOffEveryCrmEndpointAnswersNotFound() throws Exception {
        switchCrm(false);

        for (String path : CRM_ENDPOINTS) {
            assertThat(statusOf(path)).as(path).isEqualTo(404);
        }
    }

    @Test
    void withTheModuleOffProspectsStayListedAndNoDataIsDeleted() throws Exception {
        Integer prospectsBefore = jdbc.queryForObject("select count(*) from student", Integer.class);
        Integer contactsBefore = jdbc.queryForObject("select count(*) from person_contact_note", Integer.class);

        switchCrm(false);

        mockMvc.perform(get("/prospects").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from student", Integer.class)).isEqualTo(prospectsBefore);
        assertThat(jdbc.queryForObject("select count(*) from person_contact_note", Integer.class)).isEqualTo(contactsBefore);
    }

    @Test
    void withTheModuleOffEnrollmentEndpointsOfTheProgramApplicationsStayAvailable() throws Exception {
        switchCrm(false);

        mockMvc.perform(get("/informative-sessions").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk());
    }

    @Test
    void myModulesReportsTheCrmSwitch() throws Exception {
        mockMvc.perform(get("/me/modules").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.crm.enabled").value(true));

        switchCrm(false);

        mockMvc.perform(get("/me/modules").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.crm.enabled").value(false));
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
