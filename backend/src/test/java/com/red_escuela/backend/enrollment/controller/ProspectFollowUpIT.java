package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.dto.CreateProspectRequest;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class ProspectFollowUpIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RoleRepository roleRepository;

    private Long institutionId;
    private Person preceptor;
    private String preceptorToken;

    @BeforeEach
    void createInstitutionAndPreceptor() {
        transactions.executeWithoutResult(status -> {
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            institutionId = institution.getId();
            preceptor = persistPerson("PRECEPTOR");
            preceptorToken = jwtService.generateAccessToken(preceptor);
        });
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Person person = new Person();
        person.setUsername(roleName.toLowerCase() + suffix);
        person.setDni(Long.toString(Math.abs((long) suffix.hashCode())));
        person.setName("Persona");
        person.setLastname(roleName);
        person.setEmail(roleName.toLowerCase() + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        return person;
    }

    private Person newPerson(String roleName) {
        return transactions.execute(status -> persistPerson(roleName));
    }

    private String tokenFor(String roleName) {
        return jwtService.generateAccessToken(newPerson(roleName));
    }

    private Long createByStaff() throws Exception {
        String response = mockMvc.perform(post("/prospects/by-staff")
                        .header("Authorization", "Bearer " + preceptorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProspectRequest("Ana", "Paz",
                                "follow-up-" + UUID.randomUUID() + "@example.com", "1155550000", institutionId))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String changeBody(String stage, String source, Long assignedPersonId, long version) {
        return "{\"stage\":\"" + stage + "\","
                + (source == null ? "" : "\"source\":\"" + source + "\",")
                + (assignedPersonId == null ? "" : "\"assignedPersonId\":" + assignedPersonId + ",")
                + "\"version\":" + version + "}";
    }

    private org.springframework.test.web.servlet.ResultActions change(Long studentId, String token, String body) throws Exception {
        return mockMvc.perform(put("/prospects/{id}/follow-up", studentId)
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    @Test
    void prospectCreatedByStaffStartsInNewStageWithoutSourceOrAssignee() throws Exception {
        Long studentId = createByStaff();

        mockMvc.perform(get("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("NEW"))
                .andExpect(jsonPath("$.source").doesNotExist())
                .andExpect(jsonPath("$.assignedPersonId").doesNotExist())
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void selfRegisteredProspectStartsInNewStageWithWebSource() throws Exception {
        String email = "web-" + UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/prospects").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProspectRequest("Ana", "Web", email, null, institutionId))))
                .andExpect(status().isCreated());

        Map<String, Object> row = jdbc.queryForMap("""
                select f.stage, f.source from prospect_follow_up f
                join student s on s.id = f.student_id join person p on p.id = s.person_id where p.email = ?
                """, email);

        assertThat(row).containsEntry("stage", "NEW").containsEntry("source", "WEB");
    }

    @Test
    void prospectWithoutAStoredFollowUpAppearsAsNewAndTheFirstChangeCreatesIt() throws Exception {
        Long studentId = createByStaff();
        jdbc.update("delete from prospect_follow_up where student_id = ?", studentId);

        mockMvc.perform(get("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("NEW"))
                .andExpect(jsonPath("$.version").value(0));

        change(studentId, preceptorToken, changeBody("CONTACTED", null, null, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("CONTACTED"));
        assertThat(jdbc.queryForObject("select count(*) from prospect_follow_up where student_id = ?", Long.class, studentId))
                .isEqualTo(1L);
    }

    @Test
    void staffChangesStageSourceAndAssigneeAndTheCombinedFiltersRespectIt() throws Exception {
        Person assignee = newPerson("ADMINISTRATIVO");
        Long first = createByStaff();
        Long second = createByStaff();

        change(first, preceptorToken, changeBody("CONTACTED", "REFERRAL", assignee.getId(), 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("CONTACTED"))
                .andExpect(jsonPath("$.source").value("REFERRAL"))
                .andExpect(jsonPath("$.assignedPersonId").value(assignee.getId()))
                .andExpect(jsonPath("$.assignedPersonName").value("Persona ADMINISTRATIVO"))
                .andExpect(jsonPath("$.version").value(1));
        change(second, preceptorToken, changeBody("CONTACTED", "WALK_IN", null, 0)).andExpect(status().isOk());

        mockMvc.perform(get("/prospects")
                        .param("stage", "CONTACTED").param("source", "REFERRAL")
                        .param("assignedPersonId", assignee.getId().toString())
                        .header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(first))
                .andExpect(jsonPath("$.items[0].stage").value("CONTACTED"))
                .andExpect(jsonPath("$.items[0].assignedPersonName").value("Persona ADMINISTRATIVO"));
        mockMvc.perform(get("/prospects").param("source", "WALK_IN").header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(second));
        mockMvc.perform(get("/prospects").param("stage", "LOST").header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void enrolledAndLostStagesCannotBePickedByHandButKeepingTheCurrentOneIsAllowed() throws Exception {
        Long studentId = createByStaff();

        change(studentId, preceptorToken, changeBody("ENROLLED", null, null, 0)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_STAGE_NOT_SELECTABLE"));
        change(studentId, preceptorToken, changeBody("LOST", null, null, 0)).andExpect(status().isBadRequest());

        jdbc.update("update prospect_follow_up set stage = 'ENROLLED' where student_id = ?", studentId);
        change(studentId, preceptorToken, changeBody("ENROLLED", "OTHER", null, 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("ENROLLED"))
                .andExpect(jsonPath("$.source").value("OTHER"));
    }

    @Test
    void secondEditorWithAStaleVersionGetsAConflictAndDoesNotOverwriteTheFirstChange() throws Exception {
        Long studentId = createByStaff();

        change(studentId, preceptorToken, changeBody("CONTACTED", null, null, 0)).andExpect(status().isOk());
        change(studentId, tokenFor("ADMINISTRATIVO"), changeBody("MEETING", "SOCIAL_MEDIA", null, 0))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROSPECT_FOLLOW_UP_STALE"));

        Map<String, Object> row = jdbc.queryForMap("select stage, source from prospect_follow_up where student_id = ?", studentId);
        assertThat(row.get("stage")).isEqualTo("CONTACTED");
        assertThat(row.get("source")).isNull();
    }

    @Test
    void assigneeWithoutAStaffRoleThatServesProspectsIsRejected() throws Exception {
        Long studentId = createByStaff();

        change(studentId, preceptorToken, changeBody("NEW", null, newPerson("ALUMNO").getId(), 0))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_ASSIGNEE_NOT_ELIGIBLE"));
        change(studentId, preceptorToken, changeBody("NEW", null, newPerson("DOCENTE").getId(), 0))
                .andExpect(status().isBadRequest());
        change(studentId, preceptorToken, changeBody("NEW", null, 999_999_999L, 0))
                .andExpect(status().isBadRequest());
    }

    @Test
    void assigneeEligibilityAndAssignableStaffFollowTheAssignableAsOwnerTraitOfTheRole() throws Exception {
        Long studentId = createByStaff();
        Person teacher = newPerson("DOCENTE");
        Person subdirector = newPerson("SUBDIRECTOR");
        setAssignableAsOwner("DOCENTE", true);
        setAssignableAsOwner("SUBDIRECTOR", false);
        try {
            change(studentId, preceptorToken, changeBody("NEW", null, subdirector.getId(), 0))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("PROSPECT_ASSIGNEE_NOT_ELIGIBLE"));
            mockMvc.perform(get("/prospects/assignable-staff").header("Authorization", "Bearer " + preceptorToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[?(@.id == " + teacher.getId() + ")]").isNotEmpty())
                    .andExpect(jsonPath("$[?(@.id == " + subdirector.getId() + ")]").isEmpty());
            change(studentId, preceptorToken, changeBody("NEW", null, teacher.getId(), 0))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.assignedPersonId").value(teacher.getId()));
        } finally {
            setAssignableAsOwner("DOCENTE", false);
            setAssignableAsOwner("SUBDIRECTOR", true);
        }
    }

    private void setAssignableAsOwner(String roleName, boolean assignable) {
        jdbc.update("update role set assignable_as_owner = ? where name = ?", assignable, roleName);
    }

    @Test
    void changeIsAuditedWithBeforeAndAfterAndAnUnchangedSaveIsNot() throws Exception {
        Long studentId = createByStaff();

        change(studentId, preceptorToken, changeBody("NEW", null, null, 0)).andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(0));
        change(studentId, preceptorToken, changeBody("MEETING", "REFERRAL", null, 0)).andExpect(status().isOk());

        List<Map<String, Object>> audit = jdbc.queryForList("""
                select action, actor_person_id, before_value, after_value from audit_log
                where entity_type = 'PROSPECT_FOLLOW_UP' and entity_id = ?
                """, studentId);
        assertThat(audit).hasSize(1);
        assertThat(audit.get(0).get("action")).isEqualTo("PROSPECT_FOLLOW_UP_CHANGED");
        assertThat(audit.get(0).get("actor_person_id")).isEqualTo(preceptor.getId());
        assertThat(audit.get(0).get("before_value")).isEqualTo("stage=NEW,source=null,assignedPersonId=null");
        assertThat(audit.get(0).get("after_value")).isEqualTo("stage=MEETING,source=REFERRAL,assignedPersonId=null");
    }

    @Test
    void teacherAndStudentCannotReadOrChangeTheFollowUp() throws Exception {
        Long studentId = createByStaff();

        for (String role : List.of("DOCENTE", "ALUMNO")) {
            String token = tokenFor(role);
            mockMvc.perform(get("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            change(studentId, token, changeBody("CONTACTED", null, null, 0)).andExpect(status().isForbidden());
            mockMvc.perform(get("/prospects").param("stage", "NEW").header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void confirmedStudentHasNoProspectFollowUp() throws Exception {
        Long studentId = createByStaff();
        jdbc.update("update student set onboarding_status = 'CONFIRMADO' where id = ?", studentId);

        mockMvc.perform(get("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isNotFound());
        change(studentId, preceptorToken, changeBody("CONTACTED", null, null, 0)).andExpect(status().isNotFound());
    }
}
