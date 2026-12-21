package com.red_escuela.backend.identity.passkey;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.passkey.enabled=true",
        "app.passkey.rp-id=plataforma.example.edu.ar",
        "app.passkey.allowed-origins=https://plataforma.example.edu.ar",
        "auth.rate-limit.passkey.capacity=2"
})
class PasskeyRegistrationRateLimitIT extends AbstractIntegrationTest {

    private static final String USERNAME = "passkey.ratelimit.user";
    private static final String PASSWORD = "Correcta123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void createPerson() {
        cleanUp();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname("Limitada");
            person.setUsername(USERNAME);
            person.setDni("79990104");
            person.setEmail(USERNAME + "@example.com");
            person.setPassword(passwordEncoder.encode(PASSWORD));
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            entityManager.persist(person);
        });
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from passkey_challenge where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from person_passkey_handle where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from refresh_token where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from login_attempt where attempted_username = ?", USERNAME);
        jdbcTemplate.update("delete from person where username = ?", USERNAME);
    }

    @Test
    void rateLimitReturns429AfterCapacity() throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        String bearer = "Bearer " + JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(optionsRequest(bearer)).andExpect(status().isOk());
        }

        mockMvc.perform(optionsRequest(bearer)).andExpect(status().isTooManyRequests());
        assertThat(jdbcTemplate.queryForObject("select count(*) from passkey_challenge", Integer.class)).isEqualTo(2);
    }

    private MockHttpServletRequestBuilder optionsRequest(String bearer) {
        return post("/me/passkeys/registration/options").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"" + PASSWORD + "\"}");
    }
}
