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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformInstituteBrandingIT extends AbstractIntegrationTest {

    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final byte[] SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"10\"></svg>".getBytes(StandardCharsets.UTF_8);
    private static final String HEARTBEAT_BODY = "{\"appVersion\":\"2026.12.1\",\"modules\":[]}";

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
    private String credential;
    private Long instituteId;

    @BeforeEach
    void createUsersAndInstitute() throws Exception {
        adminToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("PLATFORM_ADMIN")));
        directorToken = transactions.execute(status -> jwtService.generateAccessToken(persistPerson("DIRECTOR")));
        String body = mockMvc.perform(post("/platform/institutes").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Instituto Norte\",\"webAddress\":\"https://norte.example.org\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        credential = JsonPath.read(body, "$.credential");
        instituteId = jdbc.queryForObject("select id from platform_institute where name = 'Instituto Norte'", Long.class);
    }

    @AfterEach
    void clearRegistry() {
        jdbc.update("delete from platform_institute_branding_command");
        jdbc.update("delete from platform_institute_admin_command");
        jdbc.update("delete from platform_instance_sample");
        jdbc.update("delete from platform_institute_module");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_instance_health_event");
        jdbc.update("delete from platform_instance_health");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void uploadedLogoIsPendingAndDeliveredInTheHeartbeatReplyAsBase64() throws Exception {
        String body = upload("LIGHT", SVG).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        int commandId = JsonPath.read(body, "$.commandId");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/branding").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kinds.length()").value(3))
                .andExpect(jsonPath("$.kinds[?(@.kind=='LIGHT')].state").value("PENDING"))
                .andExpect(jsonPath("$.kinds[?(@.kind=='LIGHT')].action").value("SET"))
                .andExpect(jsonPath("$.kinds[?(@.kind=='DARK')].state").value("NONE"))
                .andExpect(jsonPath("$.kinds[?(@.kind=='ICON')].state").value("NONE"));
        String reply = heartbeat(HEARTBEAT_BODY);
        assertThat((Integer) JsonPath.read(reply, "$.brandingCommands[0].commandId")).isEqualTo(commandId);
        assertThat((String) JsonPath.read(reply, "$.brandingCommands[0].kind")).isEqualTo("LIGHT");
        assertThat((String) JsonPath.read(reply, "$.brandingCommands[0].action")).isEqualTo("SET");
        assertThat((String) JsonPath.read(reply, "$.brandingCommands[0].contentType")).isEqualTo("image/svg+xml");
        assertThat(Base64.getDecoder().decode((String) JsonPath.read(reply, "$.brandingCommands[0].content"))).isEqualTo(SVG);
    }

    @Test
    void appliedOutcomeResolvesTheCommandDropsItsContentAndStopsTheDelivery() throws Exception {
        int commandId = JsonPath.read(upload("LIGHT", SVG).andReturn().getResponse().getContentAsString(), "$.commandId");

        String reply = heartbeat("{\"appVersion\":\"1\",\"modules\":[],\"brandingOutcomes\":[{\"commandId\":" + commandId + ",\"applied\":true}]}");

        assertThat((Integer) JsonPath.read(reply, "$.brandingCommands.length()")).isZero();
        mockMvc.perform(get("/platform/institutes/" + instituteId + "/branding").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.kinds[?(@.kind=='LIGHT')].state").value("APPLIED"))
                .andExpect(jsonPath("$.kinds[?(@.kind=='LIGHT')].resolvedAt").isNotEmpty());
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_branding_command where content is not null", Long.class)).isZero();
    }

    @Test
    void rejectedOutcomeKeepsTheCodeTheInstituteReported() throws Exception {
        int commandId = JsonPath.read(upload("DARK", SVG).andReturn().getResponse().getContentAsString(), "$.commandId");

        heartbeat("{\"appVersion\":\"1\",\"modules\":[],\"brandingOutcomes\":[{\"commandId\":" + commandId + ",\"applied\":false,\"rejectionCode\":\"INVALID_IMAGE\"}]}");

        mockMvc.perform(get("/platform/institutes/" + instituteId + "/branding").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.kinds[?(@.kind=='DARK')].state").value("REJECTED"))
                .andExpect(jsonPath("$.kinds[?(@.kind=='DARK')].rejectionCode").value("INVALID_IMAGE"));
    }

    @Test
    void aNewRequestForTheSameKindDiscardsThePendingOneButOtherKindsKeepTheirs() throws Exception {
        upload("LIGHT", SVG).andExpect(status().isAccepted());
        upload("DARK", SVG).andExpect(status().isAccepted());
        int latest = JsonPath.read(mockMvc.perform(delete("/platform/institutes/" + instituteId + "/branding/LIGHT")
                .header("Authorization", "Bearer " + adminToken)).andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString(), "$.commandId");

        String reply = heartbeat(HEARTBEAT_BODY);

        assertThat((Integer) JsonPath.read(reply, "$.brandingCommands.length()")).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from platform_institute_branding_command where kind = 'LIGHT'", Long.class)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select id from platform_institute_branding_command where kind = 'LIGHT'", Long.class)).isEqualTo((long) latest);
        assertThat(jdbc.queryForObject("select action from platform_institute_branding_command where kind = 'LIGHT'", String.class)).isEqualTo("REMOVE");
    }

    @Test
    void anInvalidImageIsRejectedAtUploadAndNothingIsQueued() throws Exception {
        upload("ICON", SVG).andExpect(status().isBadRequest());
        upload("LIGHT", "no es una imagen".getBytes(StandardCharsets.UTF_8)).andExpect(status().isBadRequest());
        upload("LIGHT", new byte[0]).andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("select count(*) from platform_institute_branding_command", Long.class)).isZero();
    }

    @Test
    void anImageOverOneMegabyteIsRejectedAtUpload() throws Exception {
        byte[] oversized = new byte[1_048_577];

        upload("LIGHT", oversized).andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("select count(*) from platform_institute_branding_command", Long.class)).isZero();
    }

    @Test
    void onlyPlatformAdminsManageBrandingAndAnUnknownInstituteIsNotFound() throws Exception {
        mockMvc.perform(get("/platform/institutes/" + instituteId + "/branding").header("Authorization", "Bearer " + directorToken)).andExpect(status().isForbidden());
        mockMvc.perform(delete("/platform/institutes/" + instituteId + "/branding/LIGHT").header("Authorization", "Bearer " + directorToken)).andExpect(status().isForbidden());
        mockMvc.perform(get("/platform/institutes/999999/branding").header("Authorization", "Bearer " + adminToken)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/platform/institutes/999999/branding/LIGHT").header("Authorization", "Bearer " + adminToken)).andExpect(status().isNotFound());
    }

    private ResultActions upload(String kind, byte[] content) throws Exception {
        return mockMvc.perform(multipart("/platform/institutes/" + instituteId + "/branding/" + kind).file(new MockMultipartFile("file", "logo", null, content))
                .with(request -> {
                    request.setMethod("PUT");
                    return request;
                }).header("Authorization", "Bearer " + adminToken));
    }

    private String heartbeat(String body) throws Exception {
        return mockMvc.perform(post("/platform-sync/heartbeat").header(CREDENTIAL_HEADER, credential)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setName("Paula");
        person.setLastname("Plataforma");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
