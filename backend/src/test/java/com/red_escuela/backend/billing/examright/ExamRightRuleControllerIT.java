package com.red_escuela.backend.billing.examright;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@Tag("D-578")
class ExamRightRuleControllerIT extends AbstractIntegrationTest {
    private static final String BASE = "/billing-configuration/EXAM_RIGHT/topics/EXAM_RIGHT";
    private static final LocalDate TODAY = LocalDate.of(2027, 3, 3);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        MutableClock.INSTANCE.setDate(TODAY);
    }

    private String tokenWithRole(String roleName) {
        return tokenOf(roleName, "Persona", "Prueba");
    }

    private String tokenOf(String roleName, String name, String lastname) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String username = roleName.toLowerCase() + "." + System.nanoTime();
        person.setUsername(username);
        person.setDni(Long.toString(Math.abs((long) username.hashCode())));
        person.setName(name);
        person.setLastname(lastname);
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }

    private ResultActions propose(String token) throws Exception {
        return mockMvc.perform(post(BASE + "/changes").header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"values\":{\"issuanceEnabled\":true,\"freeMonths\":12},\"effectiveFrom\":\"" + TODAY + "\",\"changeReason\":\"Acuerdo del consejo\"}"));
    }

    @Test
    void administrativeProposalWaitsForAuthorization() throws Exception {
        propose(tokenWithRole("ADMINISTRATIVO"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.authorizationRequestId").isNumber());
    }

    @Test
    void directorPublishesToday() throws Exception {
        String token = tokenWithRole("DIRECTOR");

        propose(token).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("EFFECTIVE"));

        mockMvc.perform(get(BASE + "/versions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].values.freeMonths").value(12));
    }
}
