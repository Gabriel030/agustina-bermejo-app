package com.red_escuela.backend.notification.broadcast.draft;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.notification.broadcast.specialist.WhatsAppProviderSettings;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class WhatsAppDailyLimitIT extends AbstractIntegrationTest {

    private static final String URL = "/institute-settings/notifications/whatsapp";
    private static final String LIMIT_URL = URL + "/daily-limit";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private WhatsAppProviderSettings providerSettings;

    private String directorToken;
    private String administrativeToken;
    private String deputyToken;

    @BeforeEach
    void prepare() {
        resetLimit();
        directorToken = tokenOf("DIRECTOR");
        administrativeToken = tokenOf("ADMINISTRATIVO");
        deputyToken = tokenOf("SUBDIRECTOR");
    }

    @AfterEach
    void restore() {
        resetLimit();
        jdbc.update("delete from person_role where person_id in (select id from person where username like 'wl-%')");
        jdbc.update("delete from person where username like 'wl-%'");
    }

    @Test
    void limitFallsBackToServerDefaultUntilEdited() throws Exception {
        mockMvc.perform(get(URL).header("Authorization", directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyLimit").value(250));
        assertThat(providerSettings.dailyLimit()).isEqualTo(250);
    }

    @Test
    void directorChangesLimitWithReasonAndItIsAudited() throws Exception {
        mockMvc.perform(put(LIMIT_URL).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dailyLimit\":400,\"reason\":\"Más avisos por la inscripción\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dailyLimit").value(400));

        mockMvc.perform(get(URL).header("Authorization", directorToken))
                .andExpect(jsonPath("$.dailyLimit").value(400));
        assertThat(providerSettings.dailyLimit()).isEqualTo(400);
        assertThat(jdbc.queryForObject(
                "select count(*) from audit_log where action = 'WHATSAPP_DAILY_LIMIT_CHANGED' and entity_type = 'INSTITUTE_SETTING'"
                        + " and before_value = '250' and after_value = '400' and reason = 'Más avisos por la inscripción'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select updated_by_id from whatsapp_api_limit", Long.class)).isNotNull();
    }

    @Test
    void limitOutsideOneToOneThousandIsRejected() throws Exception {
        for (String limit : new String[]{"0", "-5", "1001", "null"}) {
            mockMvc.perform(put(LIMIT_URL).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"dailyLimit\":" + limit + ",\"reason\":\"Motivo válido\"}"))
                    .andExpect(status().isBadRequest());
        }
        assertThat(jdbc.queryForObject("select daily_limit from whatsapp_api_limit", Integer.class)).isNull();
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'WHATSAPP_DAILY_LIMIT_CHANGED'", Integer.class)).isZero();
    }

    @Test
    void boundariesOneAndOneThousandAreAccepted() throws Exception {
        for (int limit : new int[]{1, 1000}) {
            mockMvc.perform(put(LIMIT_URL).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"dailyLimit\":" + limit + ",\"reason\":\"Motivo válido\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.dailyLimit").value(limit));
        }
    }

    @Test
    void reasonIsRequired() throws Exception {
        for (String body : new String[]{"{\"dailyLimit\":300}", "{\"dailyLimit\":300,\"reason\":\"  \"}", "{\"dailyLimit\":300,\"reason\":\"ab\"}"}) {
            mockMvc.perform(put(LIMIT_URL).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(jdbc.queryForObject("select daily_limit from whatsapp_api_limit", Integer.class)).isNull();
    }

    @Test
    void sameLimitIsConflict() throws Exception {
        mockMvc.perform(put(LIMIT_URL).header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dailyLimit\":250,\"reason\":\"Motivo válido\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("WHATSAPP_DAILY_LIMIT_UNCHANGED"));
    }

    @Test
    void onlyDirectorCanChangeLimit() throws Exception {
        for (String token : new String[]{administrativeToken, deputyToken}) {
            mockMvc.perform(put(LIMIT_URL).header("Authorization", token).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"dailyLimit\":300,\"reason\":\"Motivo válido\"}"))
                    .andExpect(status().isForbidden());
        }
        assertThat(jdbc.queryForObject("select daily_limit from whatsapp_api_limit", Integer.class)).isNull();
    }

    private void resetLimit() {
        jdbc.update("delete from audit_log where action = 'WHATSAPP_DAILY_LIMIT_CHANGED'");
        jdbc.update("update whatsapp_api_limit set daily_limit = null, updated_at = null, updated_by_id = null");
    }

    private String tokenOf(String role) {
        return new TransactionTemplate(transactionManager).execute(status -> {
            Person person = AudienceFreezeFixtures.person(entityManager, roleRepository, "wl-" + role.toLowerCase() + "-" + System.nanoTime(), true, role);
            return "Bearer " + jwtService.generateAccessToken(person);
        });
    }
}
