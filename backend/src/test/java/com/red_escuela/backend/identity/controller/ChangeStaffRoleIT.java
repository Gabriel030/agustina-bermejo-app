package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ChangeStaffRoleIT extends AbstractIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PermissionSnapshotCache permissionCache;

    @AfterEach
    void invalidatePermissionCache() {
        permissionCache.invalidate();
    }

    @Test
    void directorChangesTheRoleAuditsItAndClosesTheSessions() throws Exception {
        Person director = person("DIRECTOR");
        Person target = person("ADMINISTRATIVO");
        jdbc.update("insert into refresh_token (person_id, token_hash, expires_at, revoked, created_at) values (?, ?, now() + interval '1 day', false, now())",
                target.getId(), "hash" + System.nanoTime());
        long tokenVersionBefore = tokenVersion(target);

        mockMvc.perform(changeRole(director, target.getId(), "SUBDIRECTOR", "Reorganización del equipo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("SUBDIRECTOR"));

        assertThat(roleNames(target)).containsExactly("SUBDIRECTOR");
        Map<String, Object> audit = jdbc.queryForMap(
                "select before_value, after_value, reason from audit_log where action = 'STAFF_ROLE_CHANGED' and entity_id = ?",
                target.getId());
        assertThat(audit).containsEntry("before_value", "ADMINISTRATIVO")
                .containsEntry("after_value", "SUBDIRECTOR")
                .containsEntry("reason", "Reorganización del equipo");
        assertThat(jdbc.queryForObject("select count(*) from refresh_token where person_id = ? and revoked = false",
                Long.class, target.getId())).isZero();
        assertThat(tokenVersion(target)).isGreaterThan(tokenVersionBefore);
    }

    @Test
    void teacherWithActiveCommissionCannotChangeRoleAndImpactListsTheAssignment() throws Exception {
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        Instructor instructor = new Instructor();
        instructor.setPerson(teacher);
        entityManager.persist(instructor);
        SubjectSection section = fixtures.section(fixtures.subject(), fixtures.term(2060 + (int) (System.nanoTime() % 30)),
                StatusType.ACTIVE, null);
        fixtures.assignLead(section, instructor);
        entityManager.flush();

        mockMvc.perform(changeRole(director, teacher.getId(), "PRECEPTOR", "Pase a preceptoría"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STAFF_HAS_ACTIVE_TEACHING_ASSIGNMENTS"));
        mockMvc.perform(get("/staff/role-change-impact").param("fromRole", "DOCENTE").param("toRole", "PRECEPTOR")
                        .param("personId", teacher.getId().toString()).header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teachingAssignmentCount").value(1))
                .andExpect(jsonPath("$.teachingAssignments[0].kind").value("COMMISSION"))
                .andExpect(jsonPath("$.teachingAssignments[0].referenceId").value(section.getId()));

        assertThat(roleNames(teacher)).containsExactly("DOCENTE");
    }

    @Test
    void teacherWithoutAssignmentsChangesRole() throws Exception {
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");

        mockMvc.perform(changeRole(director, teacher.getId(), "PRECEPTOR", "Pase a preceptoría"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PRECEPTOR"));
    }

    @Test
    void repeatingTheSameChangeReturnsConflict() throws Exception {
        Person director = person("DIRECTOR");
        Person target = person("ADMINISTRATIVO");

        mockMvc.perform(changeRole(director, target.getId(), "SUBDIRECTOR", "Primero")).andExpect(status().isOk());
        mockMvc.perform(changeRole(director, target.getId(), "SUBDIRECTOR", "Repetido"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STAFF_ROLE_UNCHANGED"));
    }

    @Test
    void blankReasonReturnsBadRequestAndChangesNothing() throws Exception {
        Person director = person("DIRECTOR");
        Person target = person("ADMINISTRATIVO");

        mockMvc.perform(changeRole(director, target.getId(), "SUBDIRECTOR", " "))
                .andExpect(status().isBadRequest());

        assertThat(roleNames(target)).containsExactly("ADMINISTRATIVO");
    }

    @Test
    void directorChangesAnyStaffRoleIncludingTeacherAndPreceptor() throws Exception {
        Person director = person("DIRECTOR");
        Person administrative = person("ADMINISTRATIVO");
        Person preceptor = person("PRECEPTOR");

        mockMvc.perform(changeRole(director, administrative.getId(), "DOCENTE", "Pase a docencia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DOCENTE"));
        mockMvc.perform(changeRole(director, preceptor.getId(), "ADMINISTRATIVO", "Ascenso"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMINISTRATIVO"));

        assertThat(roleNames(administrative)).containsExactly("DOCENTE");
        assertThat(roleNames(preceptor)).containsExactly("ADMINISTRATIVO");
    }

    @Test
    void invalidTargetRoleReturnsBadRequest() throws Exception {
        Person director = person("DIRECTOR");
        Person target = person("ADMINISTRATIVO");

        mockMvc.perform(changeRole(director, target.getId(), "DIRECTOR", "Ascenso"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void changingTheDirectorReturnsConflict() throws Exception {
        Person director = person("DIRECTOR");

        mockMvc.perform(changeRole(director, director.getId(), "SUBDIRECTOR", "Cambio"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DIRECTOR_ROLE_NOT_CHANGEABLE"));

        assertThat(roleNames(director)).containsExactly("DIRECTOR");
    }

    @Test
    void sameRoleReturnsConflict() throws Exception {
        Person director = person("DIRECTOR");
        Person target = person("ADMINISTRATIVO");

        mockMvc.perform(changeRole(director, target.getId(), "ADMINISTRATIVO", "Sin cambio"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STAFF_ROLE_UNCHANGED"));
    }

    @Test
    void nonDirectorReturnsForbidden() throws Exception {
        Person subdirector = person("SUBDIRECTOR");
        Person target = person("ADMINISTRATIVO");

        mockMvc.perform(changeRole(subdirector, target.getId(), "SUBDIRECTOR", "Intento"))
                .andExpect(status().isForbidden());

        assertThat(roleNames(target)).containsExactly("ADMINISTRATIVO");
    }

    @Test
    void impactListsGainedAndLostPermissionsBetweenGridRows() throws Exception {
        Person director = person("DIRECTOR");
        List<String> fromCodes = grantedCodes("ADMINISTRATIVO");
        List<String> toCodes = grantedCodes("SUBDIRECTOR");

        mockMvc.perform(get("/staff/role-change-impact").param("fromRole", "ADMINISTRATIVO").param("toRole", "SUBDIRECTOR")
                        .header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromRole").value("ADMINISTRATIVO"))
                .andExpect(jsonPath("$.toRole").value("SUBDIRECTOR"))
                .andExpect(jsonPath("$.gainedPermissions.length()").value(toCodes.stream().filter(code -> !fromCodes.contains(code)).count()))
                .andExpect(jsonPath("$.lostPermissions.length()").value(fromCodes.stream().filter(code -> !toCodes.contains(code)).count()));
    }

    @Test
    void impactRejectsNonStaffRoleAndNonDirector() throws Exception {
        mockMvc.perform(get("/staff/role-change-impact").param("fromRole", "ADMINISTRATIVO").param("toRole", "DIRECTOR")
                        .header("Authorization", bearer(person("DIRECTOR"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/staff/role-change-impact").param("fromRole", "ADMINISTRATIVO").param("toRole", "SUBDIRECTOR")
                        .header("Authorization", bearer(person("ADMINISTRATIVO"))))
                .andExpect(status().isForbidden());
    }

    private List<String> grantedCodes(String role) {
        return jdbc.queryForList("select p.code from role_permission rp join permission p on p.id = rp.permission_id where rp.role = ?",
                String.class, role);
    }

    private long tokenVersion(Person person) {
        return jdbc.queryForObject("select token_version from person where id = ?", Long.class, person.getId());
    }

    private List<String> roleNames(Person person) {
        entityManager.flush();
        entityManager.clear();
        return jdbc.queryForList("select r.name from person_role pr join role r on r.id = pr.role_id where pr.person_id = ?",
                String.class, person.getId());
    }

    private MockHttpServletRequestBuilder changeRole(Person actor, Long targetId, String role, String reason) {
        return put("/staff/" + targetId + "/role")
                .header("Authorization", bearer(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"role\":\"" + role + "\",\"reason\":\"" + reason + "\"}");
    }

    private String bearer(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private Person person(String roleName) {
        String key = "cr" + System.nanoTime() + SEQUENCE.incrementAndGet();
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
