package com.red_escuela.backend.identity.passkey;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RoleRepository;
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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PasskeyEndpointsDisabledIT extends AbstractIntegrationTest {

    private static final String USERNAME = "passkey.disabled.user";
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

    @Autowired
    private RoleRepository roleRepository;

    @BeforeEach
    void createPerson() {
        cleanUp();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname("Deshabilitada");
            person.setUsername(USERNAME);
            person.setDni("79990103");
            person.setEmail(USERNAME + "@example.com");
            person.setPassword(passwordEncoder.encode(PASSWORD));
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            person.getRoles().add(roleRepository.findByName("ADMINISTRATIVO").orElseThrow());
            entityManager.persist(person);
        });
    }

    @AfterEach
    void cleanUp() {
        jdbcTemplate.update("delete from refresh_token where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from login_attempt where attempted_username = ?", USERNAME);
        jdbcTemplate.update("delete from person_role where person_id in (select id from person where username = ?)", USERNAME);
        jdbcTemplate.update("delete from person where username = ?", USERNAME);
    }

    @Test
    void endpointsReturn404WhenDisabled() throws Exception {
        MvcResult login = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}")).andReturn();
        String bearer = "Bearer " + JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken");

        expectNotAvailable(get("/me/passkeys"), bearer, null);
        expectNotAvailable(post("/me/passkeys/registration/options"), bearer, "{\"currentPassword\":\"" + PASSWORD + "\"}");
        expectNotAvailable(post("/me/passkeys/registration/verify"), bearer,
                "{\"challengeId\":\"x\",\"credential\":{\"id\":\"x\"},\"deviceName\":\"Celular\"}");
        expectNotAvailable(patch("/me/passkeys/1"), bearer, "{\"deviceName\":\"Celular\"}");
        expectNotAvailable(delete("/me/passkeys/1"), bearer, null);
        expectNotAvailable(put("/me/passkeys/settings"), bearer, "{\"requireMfaCode\":false}");
        expectNotAvailable(get("/staff/1/passkeys"), bearer, null);
        expectNotAvailable(delete("/staff/1/passkeys"), bearer, "{\"reason\":\"Celular perdido\"}");
        expectNotAvailable(get("/students/1/passkeys"), bearer, null);
        expectNotAvailable(delete("/students/1/passkeys"), bearer, "{\"reason\":\"Celular perdido\"}");
        expectNotAvailable(post("/auth/passkey/login/options"), bearer, null);
        expectNotAvailable(post("/auth/passkey/login/verify"), bearer, "{\"challengeId\":\"x\",\"credential\":{\"id\":\"x\"}}");
    }

    private void expectNotAvailable(MockHttpServletRequestBuilder request, String bearer, String body) throws Exception {
        request.header("Authorization", bearer);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        mockMvc.perform(request)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("PASSKEY_NOT_AVAILABLE"));
    }
}
