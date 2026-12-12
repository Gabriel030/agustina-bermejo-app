package com.red_escuela.backend.platform.controller;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformInstitutePanelIT extends AbstractIntegrationTest {

    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final String HEARTBEAT_BODY = """
            {"appVersion":"2026.12.1","modules":[{"code":"BILLING","enabled":true,"mode":"FULL","version":3},{"code":"ANALYTICS","enabled":false,"version":1}]}
            """;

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

    private String adminToken;
    private String directorToken;

    @BeforeEach
    void createUsers() {
        adminToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("PLATFORM_ADMIN", "Paula", "Plataforma")));
        directorToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("DIRECTOR", "Diego", "Director")));
    }

    @AfterEach
    void clearRegistry() {
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void registeredInstituteAppearsInTheListAsNeverConnectedWithoutExposingTheCredential() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");

        assertThat(credential).startsWith("ic_");
        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Instituto Norte"))
                .andExpect(jsonPath("$[0].webAddress").value("https://norte.example.org"))
                .andExpect(jsonPath("$[0].connectionState").value("NEVER_CONNECTED"))
                .andExpect(jsonPath("$[0].lastSeenAt").doesNotExist())
                .andExpect(jsonPath("$[0].credential").doesNotExist());
        assertThat(jdbc.queryForObject("select token_hash from platform_institute_credential", String.class)).isNotEqualTo(credential).hasSize(64);
    }

    @Test
    void duplicatedNameIsRejectedIgnoringCase() throws Exception {
        register("Instituto Norte", "https://norte.example.org");

        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"instituto norte\",\"webAddress\":\"https://otro.example.org\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSTITUTE_ALREADY_REGISTERED"));
    }

    @Test
    void registrationRejectsAnAddressThatIsNotHttp() throws Exception {
        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Sur\",\"webAddress\":\"ftp://sur.example.org\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void heartbeatMarksTheInstituteConnectedAndStoresVersionAndModules() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");

        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pollIntervalSeconds").value(300));

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].connectionState").value("CONNECTED"))
                .andExpect(jsonPath("$[0].appVersion").value("2026.12.1"))
                .andExpect(jsonPath("$[0].lastSeenAt").isString())
                .andExpect(jsonPath("$[0].modules.length()").value(2))
                .andExpect(jsonPath("$[0].modules[0].code").value("ANALYTICS"))
                .andExpect(jsonPath("$[0].modules[0].enabled").value(false))
                .andExpect(jsonPath("$[0].modules[1].code").value("BILLING"))
                .andExpect(jsonPath("$[0].modules[1].mode").value("FULL"));
    }

    @Test
    void secondHeartbeatUpdatesTheReportedModulesInsteadOfDuplicatingThem() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        heartbeat(credential, HEARTBEAT_BODY);

        heartbeat(credential, """
                {"appVersion":"2026.12.2","modules":[{"code":"ANALYTICS","enabled":true,"version":2}]}
                """);

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].appVersion").value("2026.12.2"))
                .andExpect(jsonPath("$[0].modules.length()").value(2))
                .andExpect(jsonPath("$[0].modules[0].enabled").value(true))
                .andExpect(jsonPath("$[0].modules[0].version").value(2));
    }

    @Test
    void instituteWithoutRecentContactIsShownOffline() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        heartbeat(credential, HEARTBEAT_BODY);
        jdbc.update("update platform_institute set last_seen_at = last_seen_at - interval '16 minutes'");

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].connectionState").value("OFFLINE"))
                .andExpect(jsonPath("$[0].lastSeenAt").isString());
    }

    @Test
    void heartbeatWithoutOrWithWrongCredentialIsRejectedAndRecordsNothing() throws Exception {
        register("Instituto Norte", "https://norte.example.org");

        mockMvc.perform(post("/platform-sync/heartbeat").contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, "ic_not-a-real-credential")
                        .contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(status().isUnauthorized());

        assertThat(jdbc.queryForObject("select count(*) from platform_institute_module", Long.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from platform_institute where last_seen_at is not null", Long.class)).isZero();
    }

    @Test
    void credentialOfOneInstituteOnlyWritesToItself() throws Exception {
        String northCredential = register("Instituto Norte", "https://norte.example.org");
        register("Instituto Sur", "https://sur.example.org");

        heartbeat(northCredential, HEARTBEAT_BODY);

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].name").value("Instituto Norte"))
                .andExpect(jsonPath("$[0].connectionState").value("CONNECTED"))
                .andExpect(jsonPath("$[1].name").value("Instituto Sur"))
                .andExpect(jsonPath("$[1].connectionState").value("NEVER_CONNECTED"))
                .andExpect(jsonPath("$[1].modules.length()").value(0));
    }

    @Test
    void revokedCredentialIsRejected() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        jdbc.update("update platform_institute_credential set revoked_at = now()");

        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void heartbeatRejectsAnInvalidBodyAfterAuthenticatingNothing() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");

        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"appVersion\":\"1\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void otherRolesCannotUseThePanelEndpoints() throws Exception {
        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + directorToken)).andExpect(status().isForbidden());
        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + directorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Sur\",\"webAddress\":\"https://sur.example.org\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes")).andExpect(status().isUnauthorized());
    }

    private String register(String name, String webAddress) throws Exception {
        String body = mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"webAddress\":\"" + webAddress + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.credential");
    }

    private void heartbeat(String credential, String body) throws Exception {
        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    private Person persistPerson(String roleName, String name, String lastname) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setName(name);
        person.setLastname(lastname);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
