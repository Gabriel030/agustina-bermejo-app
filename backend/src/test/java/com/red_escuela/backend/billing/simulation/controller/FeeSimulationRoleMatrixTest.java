package com.red_escuela.backend.billing.simulation.controller;

import com.red_escuela.backend.billing.invoice.operation.IssuingScenarioFactory;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Tag("D-542")
class FeeSimulationRoleMatrixTest extends AbstractIntegrationTest {
    private static final String BODY = """
            {"enrollmentType":"PROGRAM","enrollmentId":%d,"period":"2027-04"}
            """;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private IssuingScenarioFactory factory;

    private IssuingScenarioFactory.Learner learner;

    @BeforeEach
    void setUp() {
        MutableClock.INSTANCE.setDate(LocalDate.of(2027, 3, 10));
        learner = factory.newLearner(factory.newProgram(Currency.ARS, 80000, 50000), null);
    }

    private String tokenWithRole(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String username = roleName.toLowerCase() + "." + System.nanoTime();
        person.setUsername(username);
        person.setDni(Long.toString(Math.abs((long) username.hashCode())));
        person.setName("Persona");
        person.setLastname("Prueba");
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }

    private String studentToken() {
        Person person = studentRepository.findById(learner.studentId()).orElseThrow().getPerson();
        person.getRoles().add(roleRepository.findByName("ALUMNO").orElseThrow());
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }

    private MockHttpServletRequestBuilder withBody(MockHttpServletRequestBuilder request, String token, String body) {
        return request.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private MockHttpServletRequestBuilder simulation(String token) {
        return post("/fee-simulations").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content(String.format(BODY, learner.programEnrollmentId()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PRECEPTOR", "DOCENTE", "ALUMNO"})
    void rolesWithoutBillingReadAccessCannotSimulateAFee(String role) throws Exception {
        String token = "ALUMNO".equals(role) ? studentToken() : tokenWithRole(role);

        mockMvc.perform(simulation(token)).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @ValueSource(strings = {"DIRECTOR", "ADMINISTRATIVO"})
    void staffWithBillingReadAccessIsNotRejectedByPermissions(String role) throws Exception {
        mockMvc.perform(simulation(tokenWithRole(role))).andExpect(result -> org.assertj.core.api.Assertions.assertThat(result.getResponse().getStatus()).isNotEqualTo(403).isNotEqualTo(401));
    }

    @Test
    void anAnonymousCallerIsRejected() throws Exception {
        mockMvc.perform(post("/fee-simulations").contentType(MediaType.APPLICATION_JSON).content(String.format(BODY, learner.programEnrollmentId())))
                .andExpect(status().isUnauthorized());
    }
}
