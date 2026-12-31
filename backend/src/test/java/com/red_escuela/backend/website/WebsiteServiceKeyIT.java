package com.red_escuela.backend.website;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import com.red_escuela.backend.academicstructure.domain.CatalogArea;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.website.repository.ServiceApiKeyRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@ExtendWith(OutputCaptureExtension.class)
class WebsiteServiceKeyIT extends AbstractIntegrationTest {

    private static final String KEYS = "/platform/website/service-keys";
    private static final String CATALOG = "/integrations/web/v1/catalog";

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
    @Autowired
    private ServiceApiKeyRepository serviceApiKeyRepository;

    private String adminToken;
    private String directorToken;
    private Long adminId;

    @BeforeEach
    void enableTheModuleAndCreateUsers() {
        Person admin = transactions.execute(status -> persistPerson("PLATFORM_ADMIN"));
        adminId = admin.getId();
        adminToken = "Bearer " + jwtService.generateAccessToken(admin);
        directorToken = "Bearer " + jwtService.generateAccessToken(transactions.execute(status -> persistPerson("DIRECTOR")));
        switchWebsite(true);
    }

    @AfterEach
    void restoreSeedState() {
        jdbc.update("delete from service_api_key");
        jdbc.update("delete from price_version where price_id in (select p.id from price p join program g on g.id = p.program_id where g.name like 'Web %')");
        jdbc.update("delete from price where program_id in (select id from program where name like 'Web %')");
        jdbc.update("delete from program where name like 'Web %'");
        switchWebsite(false);
    }

    @Test
    void serviceKeyReadsPublishedCatalog() throws Exception {
        persistProgram("Web publicada", true, StatusType.ACTIVE);
        String secret = issueKey("CATALOG_READ");

        readCatalog(secret)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.schemaVersion").value(1))
                .andExpect(jsonPath("$.offerings[?(@.name == 'Web publicada')].type").value("PROGRAM"))
                .andExpect(jsonPath("$.offerings[?(@.name == 'Web publicada')].area").value(CatalogArea.values()[0].name()))
                .andExpect(jsonPath("$.offerings[?(@.name == 'Web publicada')].teachingMode").value(TeachingMode.values()[0].name()));
        assertThat(jdbc.queryForObject("select last_used_at is not null from service_api_key", Boolean.class)).isTrue();
    }

    @Test
    void unpublishedOfferingIsNotListed() throws Exception {
        persistProgram("Web oculta", false, StatusType.ACTIVE);
        persistProgram("Web inactiva", true, StatusType.INACTIVE);

        readCatalog(issueKey("CATALOG_READ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offerings[?(@.name =~ /Web .*/)]").isEmpty());
    }

    @Test
    void revokedOrExpiredKeyIsRejected() throws Exception {
        String revoked = issueKey("CATALOG_READ");
        String expired = issueKey("CATALOG_READ");
        mockMvc.perform(delete(KEYS + "/" + keyIdOf(revoked)).header("Authorization", adminToken))
                .andExpect(status().isNoContent());
        jdbc.update("update service_api_key set expires_at = ? where key_id = ?",
                LocalDateTime.now().minusDays(2), keyIdOf(expired));

        readCatalog(revoked).andExpect(status().isUnauthorized());
        readCatalog(expired).andExpect(status().isUnauthorized());
        readCatalog(revoked.substring(0, revoked.length() - 2) + "zz").andExpect(status().isUnauthorized());
        mockMvc.perform(get(CATALOG)).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongSecretForAnActiveKeyIsRejected() throws Exception {
        String secret = issueKey("CATALOG_READ");

        readCatalog("abw_" + keyIdOf(secret) + "_wrongsecret").andExpect(status().isUnauthorized());
    }

    @Test
    void keyWithoutScopeIsForbidden() throws Exception {
        readCatalog(issueKey("INTAKE_WRITE")).andExpect(status().isForbidden());
    }

    @Test
    void serviceKeyCannotReachUserEndpoints() throws Exception {
        String secret = issueKey("CATALOG_READ");

        mockMvc.perform(get("/programs").header("X-Api-Key", secret)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(KEYS).header("X-Api-Key", secret)).andExpect(status().isUnauthorized());
    }

    @Test
    void userTokenCannotReachIntegrationEndpoints() throws Exception {
        mockMvc.perform(get(CATALOG).header("Authorization", directorToken)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(CATALOG).header("Authorization", adminToken)).andExpect(status().isUnauthorized());
    }

    @Test
    void instituteUserCannotManageServiceKeys() throws Exception {
        mockMvc.perform(get(KEYS).header("Authorization", directorToken)).andExpect(status().isForbidden());
        mockMvc.perform(post(KEYS).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"web\",\"scope\":\"CATALOG_READ\"}")).andExpect(status().isForbidden());
        mockMvc.perform(delete(KEYS + "/abc").header("Authorization", directorToken)).andExpect(status().isForbidden());
    }

    @Test
    void thirdActiveKeyIsRejected() throws Exception {
        String first = issueKey("CATALOG_READ");
        String second = issueKey("CATALOG_READ");

        requestKey("CATALOG_READ").andExpect(status().isConflict());

        readCatalog(first).andExpect(status().isOk());
        readCatalog(second).andExpect(status().isOk());
        requestKey("INTAKE_WRITE").andExpect(status().isCreated());
    }

    @Test
    void concurrentIssuanceWaitsForTheScopeLock() throws Exception {
        issueKey("CATALOG_READ");

        CompletableFuture<Integer> concurrentRequest = transactions.execute(status -> {
            serviceApiKeyRepository.lockIssuanceOfScope("CATALOG_READ");
            jdbc.update("insert into service_api_key (key_id, secret_hash, name, scope, created_at, created_by_id, expires_at) "
                    + "values ('other', 'hash', 'otra', 'CATALOG_READ', now(), ?, now() + interval '1 year')", adminId);
            CompletableFuture<Integer> request = CompletableFuture.supplyAsync(this::statusOfIssuingACatalogKey);
            await().atMost(Duration.ofSeconds(10)).until(() -> jdbc.queryForObject(
                    "select count(*) from pg_locks where locktype = 'advisory' and not granted", Integer.class) > 0);
            return request;
        });

        assertThat(concurrentRequest.get()).isEqualTo(409);
    }

    @Test
    void disabledModuleHidesCatalog() throws Exception {
        String secret = issueKey("CATALOG_READ");
        switchWebsite(false);

        readCatalog(secret).andExpect(status().isNotFound());
        mockMvc.perform(get(KEYS).header("Authorization", adminToken)).andExpect(status().isNotFound());
    }

    @Test
    void secretIsNeverLogged(CapturedOutput output) throws Exception {
        String secret = issueKey("CATALOG_READ");
        readCatalog(secret).andExpect(status().isOk());

        String randomPart = secret.split("_", 3)[2];
        String listing = mockMvc.perform(get(KEYS).header("Authorization", adminToken))
                .andReturn().getResponse().getContentAsString();

        assertThat(output.getAll()).contains("keyId=" + keyIdOf(secret)).doesNotContain(randomPart);
        assertThat(listing).contains(keyIdOf(secret)).doesNotContain(randomPart, "secretHash");
        assertThat(jdbc.queryForList("select coalesce(before_value, '') || coalesce(after_value, '') || coalesce(reason, '') "
                + "from audit_log where entity_type = 'SERVICE_API_KEY'", String.class))
                .isNotEmpty()
                .noneMatch(entry -> entry.contains(randomPart));
    }

    private int statusOfIssuingACatalogKey() {
        try {
            return requestKey("CATALOG_READ").andReturn().getResponse().getStatus();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private ResultActions requestKey(String scope) throws Exception {
        return mockMvc.perform(post(KEYS).header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Web del instituto\",\"scope\":\"" + scope + "\"}"));
    }

    private String issueKey(String scope) throws Exception {
        String body = requestKey(scope).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.secret");
    }

    private ResultActions readCatalog(String secret) throws Exception {
        return mockMvc.perform(get(CATALOG).header("X-Api-Key", secret));
    }

    private static String keyIdOf(String secret) {
        return secret.split("_", 3)[1];
    }

    private void switchWebsite(boolean enabled) {
        jdbc.update("update platform_feature set enabled = ? where code = 'WEBSITE'", enabled);
        snapshotHolder.refresh();
    }

    private void persistProgram(String name, boolean visible, StatusType programStatus) {
        transactions.executeWithoutResult(status -> {
            Program program = Program.builder().name(name).currency(Currency.ARS).status(programStatus)
                    .teachingMode(TeachingMode.values()[0]).build();
            program.changeCatalogVisibility(visible, CatalogArea.values()[0], LocalDateTime.now());
            entityManager.persist(program);
            com.red_escuela.backend.billing.support.PriceFixtures.persistProgramCatalogPrices(program.getId());
        });
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setName("Persona");
        person.setLastname("Web");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
