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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformInstitutePanelIT extends AbstractIntegrationTest {

    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final String NEW_ADMIN_BODY = """
            {"firstName":"Ana","lastName":"Paz","email":"ana@example.org","documentType":"DNI","documentNumber":"30111222"}
            """;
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
        jdbc.update("delete from platform_institute_admin_command");
        jdbc.update("delete from platform_institute_admin");
        jdbc.update("delete from platform_instance_sample");
        jdbc.update("delete from platform_institute_feature_change");
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_instance_health_event");
        jdbc.update("delete from platform_instance_health");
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
    void registrationWithoutEnvironmentIsListedAsProductionWithoutHostLabel() throws Exception {
        register("Instituto Norte", "https://norte.example.org");

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].environment").value("PROD"))
                .andExpect(jsonPath("$[0].hostLabel").doesNotExist());
    }

    @Test
    void sameNameInAnotherEnvironmentIsRegisteredAsASeparateInstallationWithItsOwnCredential() throws Exception {
        String productionCredential = register("Instituto Norte", "https://norte.example.org");

        String developmentCredential = registerIn("Instituto Norte", "http://100.120.176.45:8081", "DEV", "pc-servidor");

        assertThat(developmentCredential).isNotEqualTo(productionCredential);
        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.environment == \"DEV\")].hostLabel").value("pc-servidor"))
                .andExpect(jsonPath("$[?(@.environment == \"DEV\")].webAddress").value("http://100.120.176.45:8081"));
    }

    @Test
    void duplicatedNameInTheSameEnvironmentIsRejectedIgnoringCase() throws Exception {
        registerIn("Instituto Norte", "http://100.120.176.45:8081", "DEV", null);

        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"INSTITUTO NORTE\",\"webAddress\":\"https://otro.example.org\",\"environment\":\"DEV\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSTITUTE_ALREADY_REGISTERED"));
    }

    @Test
    void listFilteredByEnvironmentReturnsOnlyThatEnvironment() throws Exception {
        register("Instituto Norte", "https://norte.example.org");
        registerIn("Instituto Norte", "http://100.120.176.45:8081", "DEV", "pc-servidor");

        mockMvc.perform(get("/platform/institutes").param("environment", "DEV").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].environment").value("DEV"));
    }

    @Test
    void registrationRejectsAnUnknownEnvironment() throws Exception {
        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Sur\",\"webAddress\":\"https://sur.example.org\",\"environment\":\"QA\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrationRejectsAHostLabelWithSpacesOrSymbols() throws Exception {
        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Sur\",\"webAddress\":\"https://sur.example.org\",\"hostLabel\":\"pc servidor!\"}"))
                .andExpect(status().isBadRequest());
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
    void editingTheInstituteChangesItsNameAndWebAddress() throws Exception {
        register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");

        mockMvc.perform(put("/platform/institutes/" + instituteId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Norte Centro\",\"webAddress\":\"https://centro.example.org\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Instituto Norte Centro"))
                .andExpect(jsonPath("$.webAddress").value("https://centro.example.org"));

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].webAddress").value("https://centro.example.org"));
    }

    @Test
    void editingKeepsTheSameNameWithoutConflictButRejectsAnotherInstitutesName() throws Exception {
        register("Instituto Norte", "https://norte.example.org");
        register("Instituto Sur", "https://sur.example.org");
        Long instituteId = instituteId("Instituto Norte");

        mockMvc.perform(put("/platform/institutes/" + instituteId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"instituto norte\",\"webAddress\":\"https://nuevo.example.org\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(put("/platform/institutes/" + instituteId).header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Sur\",\"webAddress\":\"https://nuevo.example.org\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSTITUTE_ALREADY_REGISTERED"));
    }

    @Test
    void editingAnUnknownInstituteIsNotFoundAndOtherRolesAreForbidden() throws Exception {
        String body = "{\"name\":\"Instituto X\",\"webAddress\":\"https://x.example.org\"}";
        mockMvc.perform(put("/platform/institutes/999999").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/platform/institutes/999999").header("Authorization", "Bearer " + directorToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestedAdminIsDeliveredInTheHeartbeatReplyAndResolvedWhenTheInstituteReportsIt() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");

        String body = mockMvc.perform(post("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN_BODY))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        int commandId = JsonPath.read(body, "$.commandId");

        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.adminCommands.length()").value(1))
                .andExpect(jsonPath("$.adminCommands[0].type").value("CREATE"))
                .andExpect(jsonPath("$.adminCommands[0].email").value("ana@example.org"));

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.commands[0].status").value("PENDING"))
                .andExpect(jsonPath("$.commands[0].fullName").value("Ana Paz"));

        heartbeat(credential, "{\"appVersion\":\"1\",\"modules\":[],\"admins\":[{\"email\":\"ana@example.org\",\"fullName\":\"Ana Paz\",\"active\":true}],"
                + "\"adminResults\":[{\"commandId\":" + commandId + ",\"applied\":true}]}");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.admins.length()").value(1))
                .andExpect(jsonPath("$.admins[0].active").value(true))
                .andExpect(jsonPath("$.commands[0].status").value("APPLIED"));
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_admin_command where document_number is not null", Long.class)).isZero();
        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(jsonPath("$.adminCommands.length()").value(0));
    }

    @Test
    void rejectedAdminCommandKeepsTheCodeTheInstituteReported() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        String body = mockMvc.perform(post("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN_BODY))
                .andReturn().getResponse().getContentAsString();
        int commandId = JsonPath.read(body, "$.commandId");

        heartbeat(credential, "{\"appVersion\":\"1\",\"modules\":[],\"adminResults\":[{\"commandId\":" + commandId + ",\"applied\":false,\"rejectionCode\":\"EMAIL_IN_USE\"}]}");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.commands[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.commands[0].rejectionCode").value("EMAIL_IN_USE"));
    }

    @Test
    void aSecondPendingCreationForTheSameEmailIsRefused() throws Exception {
        register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        mockMvc.perform(post("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN_BODY)).andExpect(status().isAccepted());

        mockMvc.perform(post("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ADMIN_COMMAND_ALREADY_PENDING"));
    }

    @Test
    void theOnlyActiveAdminCannotBeDeactivatedButAnotherCan() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        heartbeat(credential, "{\"appVersion\":\"1\",\"modules\":[],\"admins\":[{\"email\":\"ana@example.org\",\"fullName\":\"Ana Paz\",\"active\":true}]}");

        mockMvc.perform(post("/platform/institutes/" + instituteId + "/admins/deactivation").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"ana@example.org\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("LAST_ACTIVE_ADMIN"));

        heartbeat(credential, "{\"appVersion\":\"1\",\"modules\":[],\"admins\":[{\"email\":\"ana@example.org\",\"fullName\":\"Ana Paz\",\"active\":true},"
                + "{\"email\":\"leo@example.org\",\"fullName\":\"Leo Gil\",\"active\":true}]}");
        mockMvc.perform(post("/platform/institutes/" + instituteId + "/admins/deactivation").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"ana@example.org\"}"))
                .andExpect(status().isAccepted());
    }

    @Test
    void registeringWithAFirstAdminLeavesItsCreationPending() throws Exception {
        mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Este\",\"webAddress\":\"https://este.example.org\",\"firstAdmin\":" + NEW_ADMIN_BODY + "}"))
                .andExpect(status().isCreated());
        Long instituteId = instituteId("Instituto Este");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/admins").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.commands.length()").value(1))
                .andExpect(jsonPath("$.commands[0].type").value("CREATE"))
                .andExpect(jsonPath("$.commands[0].status").value("PENDING"));
    }

    @Test
    void otherRolesCannotManageAdminsAndAnUnknownInstituteIsNotFound() throws Exception {
        mockMvc.perform(get("/platform/institutes/1/admins").header("Authorization", "Bearer " + directorToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/999999/admins").header("Authorization", "Bearer " + adminToken)).andExpect(status().isNotFound());
        mockMvc.perform(post("/platform/institutes/999999/admins").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_ADMIN_BODY))
                .andExpect(status().isNotFound());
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

    @Test
    void requestedChangeStaysPendingUntilTheInstituteConfirmsAndTheHistoryKeepsWhoWhenAndWhy() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        heartbeat(credential, HEARTBEAT_BODY);

        String body = requestChange(instituteId, "ANALYTICS", true, "Habilitamos analítica para el cierre").andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.code").value("ANALYTICS"))
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.reason").value("Habilitamos analítica para el cierre"))
                .andExpect(jsonPath("$.requestedBy.fullName").value("Paula Plataforma"))
                .andExpect(jsonPath("$.requestedAt").isString())
                .andReturn().getResponse().getContentAsString();
        Integer changeId = JsonPath.read(body, "$.id");

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].pendingChanges.length()").value(1))
                .andExpect(jsonPath("$[0].pendingChanges[0].changeId").value(changeId))
                .andExpect(jsonPath("$[0].pendingChanges[0].code").value("ANALYTICS"))
                .andExpect(jsonPath("$[0].modules[0].enabled").value(false));
        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desired.length()").value(1))
                .andExpect(jsonPath("$.desired[0].changeId").value(changeId))
                .andExpect(jsonPath("$.desired[0].code").value("ANALYTICS"))
                .andExpect(jsonPath("$.desired[0].enabled").value(true))
                .andExpect(jsonPath("$.desired[0].reason").value("Habilitamos analítica para el cierre"));
        mockMvc.perform(get("/platform/institutes/" + instituteId + "/feature-changes").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("PENDING"));

        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modules\":[{\"code\":\"ANALYTICS\",\"enabled\":true,\"version\":2}],\"results\":[{\"changeId\":" + changeId + ",\"applied\":true}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desired.length()").value(0));

        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].pendingChanges.length()").value(0));
        mockMvc.perform(get("/platform/institutes/" + instituteId + "/feature-changes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.content[0].status").value("APPLIED"))
                .andExpect(jsonPath("$.content[0].resolvedAt").isString());
    }

    @Test
    void changeIsResolvedAsAppliedWhenTheInstituteReportsTheRequestedStateWithoutAnOutcome() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        heartbeat(credential, HEARTBEAT_BODY);
        requestChange(instituteId, "ANALYTICS", true, "Habilitamos analítica para el cierre").andExpect(status().isAccepted());

        heartbeat(credential, "{\"modules\":[{\"code\":\"ANALYTICS\",\"enabled\":true,\"version\":2}]}");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/feature-changes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.content[0].status").value("APPLIED"));
    }

    @Test
    void rejectionReportedByTheInstituteIsRecordedWithItsCode() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        heartbeat(credential, HEARTBEAT_BODY);
        Integer changeId = JsonPath.read(requestChange(instituteId, "ANALYTICS", true, "Habilitamos analítica para el cierre")
                .andReturn().getResponse().getContentAsString(), "$.id");

        heartbeat(credential, "{\"modules\":[],\"results\":[{\"changeId\":" + changeId + ",\"applied\":false,\"rejectionCode\":\"UNKNOWN_FEATURE\"}]}");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/feature-changes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.content[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.content[0].rejectionCode").value("UNKNOWN_FEATURE"));
        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].pendingChanges.length()").value(0));
    }

    @Test
    void aNewRequestForTheSameModuleSupersedesThePendingOne() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        heartbeat(credential, HEARTBEAT_BODY);
        requestChange(instituteId, "ANALYTICS", true, "Primer pedido de analítica").andExpect(status().isAccepted());

        requestChange(instituteId, "ANALYTICS", true, "Segundo pedido de analítica").andExpect(status().isAccepted());

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/feature-changes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].reason").value("Segundo pedido de analítica"))
                .andExpect(jsonPath("$.content[0].status").value("PENDING"))
                .andExpect(jsonPath("$.content[1].status").value("SUPERSEDED"));
        mockMvc.perform(get("/platform/institutes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$[0].pendingChanges.length()").value(1));
    }

    @Test
    void requestIsRefusedWithAShortReasonAModeFeatureAnUnknownInstituteOrAnUnchangedState() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        heartbeat(credential, HEARTBEAT_BODY);

        requestChange(instituteId, "ANALYTICS", true, "ok").andExpect(status().isBadRequest());
        requestChange(instituteId, "BILLING", false, "Apagamos facturación").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("FEATURE_CHANGE_NOT_SUPPORTED_FROM_PANEL"));
        requestChange(instituteId + 999, "ANALYTICS", true, "Habilitamos analítica").andExpect(status().isNotFound());
        requestChange(instituteId, "ANALYTICS", false, "Dejamos analítica como está").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("FEATURE_ALREADY_IN_REQUESTED_STATE"));
        mockMvc.perform(put("/platform/institutes/" + instituteId + "/features/ANALYTICS").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Sin estado pedido\"}"))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_feature_change", Long.class)).isZero();
    }

    @Test
    void aChangeIsOnlyOfferedToItsOwnInstituteAndAnotherCredentialCannotResolveIt() throws Exception {
        String northCredential = register("Instituto Norte", "https://norte.example.org");
        String southCredential = register("Instituto Sur", "https://sur.example.org");
        Long northId = instituteId("Instituto Norte");
        heartbeat(northCredential, HEARTBEAT_BODY);
        heartbeat(southCredential, HEARTBEAT_BODY);
        Integer changeId = JsonPath.read(requestChange(northId, "ANALYTICS", true, "Habilitamos analítica para el cierre")
                .andReturn().getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, southCredential)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"modules\":[],\"results\":[{\"changeId\":" + changeId + ",\"applied\":true}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.desired.length()").value(0));

        mockMvc.perform(get("/platform/institutes/" + northId + "/feature-changes").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.content[0].status").value("PENDING"));
    }

    @Test
    void otherRolesCannotRequestOrReadFeatureChanges() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");
        heartbeat(credential, HEARTBEAT_BODY);

        mockMvc.perform(put("/platform/institutes/" + instituteId + "/features/ANALYTICS").header("Authorization", "Bearer " + directorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true,\"reason\":\"Habilitamos analítica\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/" + instituteId + "/feature-changes").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/" + instituteId + "/feature-changes")).andExpect(status().isUnauthorized());
    }

    @Test
    void regeneratingTheCredentialRevokesTheOldOneAndTheNewOneAuthenticatesTheHeartbeat() throws Exception {
        String oldCredential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");

        String newCredential = regenerate(instituteId, "Se filtró la credencial anterior");

        assertThat(newCredential).startsWith("ic_").isNotEqualTo(oldCredential);
        mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, oldCredential)
                        .contentType(MediaType.APPLICATION_JSON).content(HEARTBEAT_BODY))
                .andExpect(status().isUnauthorized());
        heartbeat(newCredential, HEARTBEAT_BODY);
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_credential where institute_id = ? and revoked_at is null", Integer.class, instituteId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_credential where institute_id = ? and revoked_at is not null", Integer.class, instituteId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select token_hash from platform_institute_credential where revoked_at is null", String.class)).isNotEqualTo(newCredential).hasSize(64);
    }

    @Test
    void regeneratingTheCredentialIsRecordedInTheAuditLogWithoutTheCredential() throws Exception {
        register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");

        String newCredential = regenerate(instituteId, "Rotación semestral de credenciales");

        assertThat(jdbc.queryForObject(
                "select count(*) from audit_log where action = 'INSTITUTE_CREDENTIAL_REGENERATED' and entity_type = 'PLATFORM_INSTITUTE' and entity_id = ? and reason = ?",
                Integer.class, instituteId, "Rotación semestral de credenciales")).isEqualTo(1);
        assertThat(jdbc.queryForList("select coalesce(before_value, '') || coalesce(after_value, '') || coalesce(reason, '') from audit_log", String.class))
                .noneMatch(row -> row.contains(newCredential));
        mockMvc.perform(get("/platform/audit-log").param("entityType", "PLATFORM_INSTITUTE").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].action").value("INSTITUTE_CREDENTIAL_REGENERATED"));
    }

    @Test
    void regeneratingTheCredentialOfAnUnknownInstituteIsNotFound() throws Exception {
        mockMvc.perform(post("/platform/institutes/999999/credential/regeneration").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Motivo suficientemente largo\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void regeneratingTheCredentialRequiresAReasonOfAtLeastTenCharacters() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");

        mockMvc.perform(post("/platform/institutes/" + instituteId + "/credential/regeneration").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"corto\"}"))
                .andExpect(status().isBadRequest());
        heartbeat(credential, HEARTBEAT_BODY);
    }

    @Test
    void onlyThePlatformAdministratorCanRegenerateTheCredential() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        Long instituteId = instituteId("Instituto Norte");

        mockMvc.perform(post("/platform/institutes/" + instituteId + "/credential/regeneration").header("Authorization", "Bearer " + directorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Motivo suficientemente largo\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/platform/institutes/" + instituteId + "/credential/regeneration")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Motivo suficientemente largo\"}"))
                .andExpect(status().isUnauthorized());
        heartbeat(credential, HEARTBEAT_BODY);
    }

    private String regenerate(Long instituteId, String reason) throws Exception {
        String body = mockMvc.perform(post("/platform/institutes/" + instituteId + "/credential/regeneration").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + reason + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.instituteId").value(instituteId))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.credential");
    }

    private org.springframework.test.web.servlet.ResultActions requestChange(Long instituteId, String code, boolean enabled, String reason) throws Exception {
        return mockMvc.perform(put("/platform/institutes/" + instituteId + "/features/" + code).header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"enabled\":" + enabled + ",\"reason\":\"" + reason + "\"}"));
    }

    private Long instituteId(String name) {
        return jdbc.queryForObject("select id from platform_institute where name = ?", Long.class, name);
    }

    @Test
    void heartbeatWithMetricsStoresTheSampleWithItsValuesAndTheReportInterval() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");

        heartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(1)));

        Map<String, Object> sample = jdbc.queryForMap("select * from platform_instance_sample");
        assertThat(sample.get("window_seconds")).isEqualTo(60);
        assertThat(sample.get("partial")).isEqualTo(false);
        assertThat(sample.get("sampled_at").toString()).startsWith("2026-12-21 10:00:00");
        assertThat(((BigDecimal) sample.get("host_cpu_percent")).doubleValue()).isEqualTo(23.4);
        assertThat(sample.get("host_mem_total_bytes")).isEqualTo(17179869184L);
        assertThat(sample.get("jvm_heap_used_bytes")).isEqualTo(402653184L);
        assertThat(sample.get("requests_total")).isEqualTo(412);
        assertThat(sample.get("requests_5xx")).isEqualTo(2);
        assertThat(sample.get("latency_p95_ms")).isEqualTo(240);
        assertThat(sample.get("pool_active")).isEqualTo(3);
        assertThat(sample.get("db_size_bytes")).isEqualTo(734003200L);
        assertThat(sample.get("backup_last_run_ok")).isEqualTo(true);
        assertThat(sample.get("last_migration")).isEqualTo(635);
        assertThat(sample.get("jobs_failing")).isEqualTo(1);
        assertThat(sample.get("app_version")).isEqualTo("2026.12.1");
        assertThat(sample.get("top_routes").toString()).contains("/students/{id}").contains("GET");
        assertThat(sample.get("top_error_codes").toString()).contains("STUDENT_NOT_FOUND");
        assertThat(jdbc.queryForObject("select report_interval_seconds from platform_institute", Integer.class)).isEqualTo(60);
    }

    @Test
    void heartbeatRepeatingTheSameSampledAtKeepsASingleRowAndStillAnswersOk() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");

        heartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(1)));
        heartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(1)));
        heartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:01:00", routesJson(1)));

        assertThat(jdbc.queryForObject("select count(*) from platform_instance_sample", Long.class)).isEqualTo(2L);
    }

    @Test
    void heartbeatWithoutMetricsStoresNoSampleAndKeepsTheReportIntervalEmpty() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");

        heartbeat(credential, HEARTBEAT_BODY);

        assertThat(jdbc.queryForObject("select count(*) from platform_instance_sample", Long.class)).isZero();
        assertThat(jdbc.queryForObject("select report_interval_seconds from platform_institute", Integer.class)).isNull();
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_module", Long.class)).isEqualTo(2L);
    }

    @Test
    void heartbeatWithARouteOutsideTheAllowedCharactersIsRejectedAndStoresNothing() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        String route = "{\"method\":\"GET\",\"route\":\"/students?name=Ana\",\"count\":1}";

        postHeartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", "[" + route + "]")).andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("select count(*) from platform_instance_sample", Long.class)).isZero();
    }

    @Test
    void heartbeatWithMoreThanTwentyRoutesIsRejected() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");

        postHeartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(21))).andExpect(status().isBadRequest());
        postHeartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(20))).andExpect(status().isOk());
    }

    @Test
    void heartbeatWithAnUnknownHttpMethodOrAnOutOfRangeIntervalOrPercentIsRejected() throws Exception {
        String credential = register("Instituto Norte", "https://norte.example.org");
        String badMethod = "[{\"method\":\"TRACE\",\"route\":\"/a\",\"count\":1}]";

        postHeartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", badMethod)).andExpect(status().isBadRequest());
        postHeartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(1)).replace("\"intervalSeconds\":60", "\"intervalSeconds\":5"))
                .andExpect(status().isBadRequest());
        postHeartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(1)).replace("\"cpuPercent\":23.4", "\"cpuPercent\":101"))
                .andExpect(status().isBadRequest());
        postHeartbeat(credential, heartbeatBodyWithMetrics("2026-12-21T10:00:00", routesJson(1)).replace("\"status5xx\":2", "\"status5xx\":-1"))
                .andExpect(status().isBadRequest());
    }

    private String routesJson(int routes) {
        return IntStream.rangeClosed(1, routes)
                .mapToObj(index -> "{\"method\":\"GET\",\"route\":\"/students/{id}/" + index + "\",\"count\":96,\"errors4xx\":3,\"errors5xx\":0,\"p95Ms\":180}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private String heartbeatBodyWithMetrics(String sampledAt, String topRoutes) {
        return """
                {"appVersion":"2026.12.1","intervalSeconds":60,"modules":[],"metrics":{"sampledAt":"%s","windowSeconds":60,"partial":false,
                "host":{"cpuPercent":23.4,"load1":0.7,"memTotalBytes":17179869184,"memAvailableBytes":9663676416,"diskTotalBytes":512110190592,"diskFreeBytes":301989888000,"uptimeSeconds":1209600},
                "jvm":{"heapUsedBytes":402653184,"heapMaxBytes":805306368,"processCpuPercent":4.1,"uptimeSeconds":86400},
                "http":{"total":412,"status2xx":380,"status3xx":6,"status4xx":24,"status5xx":2,"p50Ms":18,"p95Ms":240,"p99Ms":610,
                  "topRoutes":%s,"topErrorCodes":[{"status":404,"code":"STUDENT_NOT_FOUND","count":7}]},
                "database":{"poolActive":3,"poolMax":20,"poolPending":0,"sizeBytes":734003200,"connections":9,"maxConnections":100,"longestQueryMs":120,
                  "backup":{"lastSuccessAt":"2026-12-21T03:12:00","lastRunOk":true},"lastMigration":635},
                "app":{"outboxOldestSeconds":0,"deadLetters":0,"jobsStale":0,"jobsStaleCritical":0,"jobsFailing":1,"circuitsOpen":0}}}
                """.formatted(sampledAt, topRoutes);
    }

    private ResultActions postHeartbeat(String credential, String body) throws Exception {
        return mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String register(String name, String webAddress) throws Exception {
        String body = mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"webAddress\":\"" + webAddress + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.credential");
    }

    private String registerIn(String name, String webAddress, String environment, String hostLabel) throws Exception {
        String hostLabelField = hostLabel == null ? "" : ",\"hostLabel\":\"" + hostLabel + "\"";
        String body = mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"webAddress\":\"" + webAddress + "\",\"environment\":\"" + environment + "\"" + hostLabelField + "}"))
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
