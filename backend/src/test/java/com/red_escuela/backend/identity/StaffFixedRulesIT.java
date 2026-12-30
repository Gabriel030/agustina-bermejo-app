package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.dto.CreateStaffRequest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StaffFixedRulesIT extends AbstractIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PermissionSnapshotCache permissionCache;

    @BeforeEach
    @AfterEach
    void invalidatePermissionCache() {
        permissionCache.invalidate();
    }

    @Test
    void staffListShowsEachActorOnlyTheRolesItsFixedVisibilityRuleAllows() throws Exception {
        Person administrative = person("ADMINISTRATIVO");
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");
        Person preceptor = person("PRECEPTOR");
        Person subdirector = person("SUBDIRECTOR");
        Person otherAdministrative = person("ADMINISTRATIVO");

        List<Long> seenByAdministrative = listedStaffIds(administrative);
        List<Long> seenByDirector = listedStaffIds(director);

        assertThat(seenByAdministrative).contains(teacher.getId(), preceptor.getId())
                .doesNotContain(subdirector.getId(), otherAdministrative.getId());
        assertThat(seenByDirector).contains(teacher.getId(), preceptor.getId(), subdirector.getId(),
                otherAdministrative.getId());
    }

    @Test
    void staffCreationIsLimitedToTheRolesTheActorRoleMayAssign() throws Exception {
        Person administrative = person("ADMINISTRATIVO");
        Person director = person("DIRECTOR");

        assertThat(createStaffAs(administrative, "DOCENTE")).isEqualTo(201);
        assertThat(createStaffAs(administrative, "PRECEPTOR")).isEqualTo(201);
        assertThat(createStaffAs(administrative, "ADMINISTRATIVO")).isEqualTo(403);
        assertThat(createStaffAs(administrative, "SUBDIRECTOR")).isEqualTo(403);
        assertThat(createStaffAs(director, "ADMINISTRATIVO")).isEqualTo(201);
        assertThat(createStaffAs(director, "SUBDIRECTOR")).isEqualTo(201);
        assertThat(createStaffAs(director, "DOCENTE")).isEqualTo(201);
        assertThat(createStaffAs(director, "PRECEPTOR")).isEqualTo(201);
    }

    @Test
    void staffAssignmentsRecordAccessFollowsTheFixedVisibilityRule() throws Exception {
        Person administrative = person("ADMINISTRATIVO");
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");
        Person otherTeacher = person("DOCENTE");
        Person subdirector = person("SUBDIRECTOR");

        assertThat(assignmentsStatus(administrative, teacher)).isEqualTo(200);
        assertThat(assignmentsStatus(administrative, subdirector)).isEqualTo(404);
        assertThat(assignmentsStatus(director, subdirector)).isEqualTo(200);
        assertThat(assignmentsStatus(teacher, teacher)).isEqualTo(200);
        assertThat(assignmentsStatus(teacher, otherTeacher)).isEqualTo(404);
    }

    private List<Long> listedStaffIds(Person actor) throws Exception {
        String body = mockMvc.perform(get("/staff").header("Authorization", bearer(actor)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : objectMapper.readTree(body)) {
            ids.add(item.get("id").asLong());
        }
        return ids;
    }

    @Test
    void staffCreationWithATakenEmailIsRejectedNamingTheEmail() throws Exception {
        Person director = person("DIRECTOR");
        Person existing = person("DOCENTE");
        String key = "fr" + System.nanoTime() + SEQUENCE.incrementAndGet();
        CreateStaffRequest request = new CreateStaffRequest("Nombre", "Apellido", existing.getEmail().value(),
                String.valueOf(60000000 + SEQUENCE.incrementAndGet()), null, "Calle", "1", null, key, null, null, null,
                "PRECEPTOR");

        var response = mockMvc.perform(post("/staff").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(director))
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse();

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(objectMapper.readTree(response.getContentAsString()).get("code").asString())
                .isEqualTo("EMAIL_ALREADY_EXISTS");
    }

    private int createStaffAs(Person actor, String role) throws Exception {
        int number = SEQUENCE.incrementAndGet();
        String key = "fr" + System.nanoTime() + number;
        CreateStaffRequest request = new CreateStaffRequest("Nombre", "Apellido", key + "@example.com",
                String.valueOf(60000000 + number), null, "Calle", "1", null, "Ciudad", null, null, null, role);
        return mockMvc.perform(post("/staff").contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", bearer(actor))
                        .content(objectMapper.writeValueAsString(request)))
                .andReturn().getResponse().getStatus();
    }

    private int assignmentsStatus(Person actor, Person target) throws Exception {
        return mockMvc.perform(get("/staff/" + target.getId() + "/assignments").header("Authorization", bearer(actor)))
                .andReturn().getResponse().getStatus();
    }

    private String bearer(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private Person person(String roleName) {
        String key = "fr" + System.nanoTime() + SEQUENCE.incrementAndGet();
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Persona");
        person.setLastname(key);
        person.setUsername(key);
        person.setEmail(key + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
