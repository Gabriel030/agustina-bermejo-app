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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class ProspectContactTaskIT extends AbstractIntegrationTest {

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

    private String tokenOf(Person person) {
        return jwtService.generateAccessToken(person);
    }

    private Long createProspect() throws Exception {
        String response = mockMvc.perform(post("/prospects/by-staff")
                        .header("Authorization", "Bearer " + preceptorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateProspectRequest("Ana", "Paz",
                                "crm-" + UUID.randomUUID() + "@example.com", "1155550000", institutionId))))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private ResultActions registerContact(Long studentId, String token, String type, String note) throws Exception {
        return mockMvc.perform(post("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"" + type + "\",\"note\":\"" + note + "\"}"));
    }

    private ResultActions createTask(Long studentId, String token, String description, LocalDate dueDate, Long assigneeId)
            throws Exception {
        return mockMvc.perform(post("/prospects/{id}/tasks", studentId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\":\"" + description + "\",\"dueDate\":\"" + dueDate + "\""
                        + (assigneeId == null ? "" : ",\"assignedPersonId\":" + assigneeId) + "}"));
    }

    private long taskId(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get("id").asLong();
    }

    private ResultActions myTasks(String token, String filter, int page, int size) throws Exception {
        var request = get("/prospect-tasks/mine").header("Authorization", "Bearer " + token)
                .param("page", Integer.toString(page)).param("size", Integer.toString(size));
        if (filter != null) {
            request = request.param("filter", filter);
        }
        return mockMvc.perform(request);
    }

    private ResultActions claim(Long studentId, String token, long version) throws Exception {
        return mockMvc.perform(post("/prospects/{id}/follow-up/claim", studentId).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"version\":" + version + "}"));
    }

    @Test
    void newestContactComesFirstWithAuthorAndDateAndTheListIsPaged() throws Exception {
        Long studentId = createProspect();
        registerContact(studentId, preceptorToken, "CALL", "Primera llamada").andExpect(status().isCreated());
        registerContact(studentId, tokenOf(newPerson("ADMINISTRATIVO")), "VISIT", "Vino a ver las aulas")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorName").value("Persona ADMINISTRATIVO"));
        registerContact(studentId, preceptorToken, "NOTE", "Nota final").andExpect(status().isCreated());

        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + preceptorToken)
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].note").value("Nota final"))
                .andExpect(jsonPath("$.items[0].type").value("NOTE"))
                .andExpect(jsonPath("$.items[0].authorPersonId").value(preceptor.getId()))
                .andExpect(jsonPath("$.items[0].createdAt").isNotEmpty())
                .andExpect(jsonPath("$.items[1].note").value("Vino a ver las aulas"));
        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + preceptorToken)
                        .param("size", "2").param("page", "1"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].note").value("Primera llamada"));
    }

    @Test
    void contactWithoutNoteOrWithAnUnknownTypeIsRejected() throws Exception {
        Long studentId = createProspect();

        registerContact(studentId, preceptorToken, "CALL", " ").andExpect(status().isBadRequest());
        registerContact(studentId, preceptorToken, "TELEGRAM", "hola").andExpect(status().isBadRequest());
    }

    @Test
    void aTaskWithAPastDueDateIsOverdueUntilItIsCompleted() throws Exception {
        Long studentId = createProspect();
        LocalDate today = LocalDate.now();
        long overdue = taskId(createTask(studentId, preceptorToken, "Llamar", today.minusDays(1), null)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.overdue").value(true))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.assignedPersonId").value(preceptor.getId())));
        createTask(studentId, preceptorToken, "Enviar plan", today, null).andExpect(jsonPath("$.overdue").value(false));
        createTask(studentId, preceptorToken, "Recordar cierre", today.plusDays(3), null)
                .andExpect(jsonPath("$.overdue").value(false));

        mockMvc.perform(post("/prospect-tasks/{id}/completion", overdue).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.overdue").value(false))
                .andExpect(jsonPath("$.completedAt").isNotEmpty());
        mockMvc.perform(get("/prospects/{id}/tasks", studentId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items[0].status").value("OPEN"))
                .andExpect(jsonPath("$.items[2].status").value("DONE"));
    }

    @Test
    void overdueTasksNeverCreateNotificationsOrDeliveries() throws Exception {
        Long studentId = createProspect();
        long notifications = jdbc.queryForObject("select count(*) from notification", Long.class);
        long deliveries = jdbc.queryForObject("select count(*) from notification_delivery", Long.class);

        createTask(studentId, preceptorToken, "Vencida", LocalDate.now().minusDays(5), null).andExpect(status().isCreated());
        registerContact(studentId, preceptorToken, "MESSAGE", "Se dejó mensaje").andExpect(status().isCreated());
        myTasks(preceptorToken, "OVERDUE", 0, 25).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("select count(*) from notification", Long.class)).isEqualTo(notifications);
        assertThat(jdbc.queryForObject("select count(*) from notification_delivery", Long.class)).isEqualTo(deliveries);
    }

    @Test
    void myTasksShowsOnlyTheOnesAssignedToTheCallerSplitByFilterAndPaged() throws Exception {
        Person other = newPerson("ADMINISTRATIVO");
        String otherToken = tokenOf(other);
        Long studentId = createProspect();
        LocalDate today = LocalDate.now();
        createTask(studentId, preceptorToken, "Vencida mia", today.minusDays(2), null).andExpect(status().isCreated());
        createTask(studentId, preceptorToken, "Hoy mia", today, null).andExpect(status().isCreated());
        createTask(studentId, preceptorToken, "Proxima mia", today.plusDays(2), null).andExpect(status().isCreated());
        createTask(studentId, preceptorToken, "De otra persona", today, other.getId()).andExpect(status().isCreated());

        myTasks(preceptorToken, null, 0, 25).andExpect(jsonPath("$.totalElements").value(3));
        myTasks(preceptorToken, "OVERDUE", 0, 25).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].description").value("Vencida mia"))
                .andExpect(jsonPath("$.items[0].studentId").value(studentId))
                .andExpect(jsonPath("$.items[0].prospectName").value("Ana Paz"));
        myTasks(preceptorToken, "TODAY", 0, 25).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].description").value("Hoy mia"));
        myTasks(preceptorToken, "UPCOMING", 0, 25).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].description").value("Proxima mia"));
        myTasks(preceptorToken, null, 1, 2).andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items[0].description").value("Proxima mia"));
        myTasks(otherToken, null, 0, 25).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].description").value("De otra persona"));
    }

    @Test
    void myTasksDropsTheOnesOfAPersonWhoIsNoLongerAProspectAndDoneOnes() throws Exception {
        Long studentId = createProspect();
        long done = taskId(createTask(studentId, preceptorToken, "Hecha", LocalDate.now(), null));
        createTask(studentId, preceptorToken, "Pendiente", LocalDate.now(), null).andExpect(status().isCreated());
        mockMvc.perform(post("/prospect-tasks/{id}/completion", done).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk());

        myTasks(preceptorToken, null, 0, 25).andExpect(jsonPath("$.totalElements").value(1));
        jdbc.update("update student set onboarding_status = 'CONFIRMADO' where id = ?", studentId);
        myTasks(preceptorToken, null, 0, 25).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void teacherAndStudentCannotReadOrWriteContactsTasksOrClaim() throws Exception {
        Long studentId = createProspect();
        long taskId = taskId(createTask(studentId, preceptorToken, "Llamar", LocalDate.now(), null));

        for (String role : List.of("DOCENTE", "ALUMNO")) {
            String token = tokenOf(newPerson(role));
            mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/prospects/{id}/tasks", studentId).header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
            registerContact(studentId, token, "CALL", "x").andExpect(status().isForbidden());
            createTask(studentId, token, "x", LocalDate.now(), null).andExpect(status().isForbidden());
            claim(studentId, token, 0).andExpect(status().isForbidden());
            myTasks(token, null, 0, 25).andExpect(status().isForbidden());
            mockMvc.perform(post("/prospect-tasks/{id}/completion", taskId).header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void theProspectOwnAccountNeverSeesNotesOrTasksAboutThem() throws Exception {
        Long studentId = createProspect();
        registerContact(studentId, preceptorToken, "NOTE", "Interno").andExpect(status().isCreated());
        Long personId = jdbc.queryForObject("select person_id from student where id = ?", Long.class, studentId);
        String prospectToken = transactions.execute(status ->
                jwtService.generateAccessToken(entityManager.find(Person.class, personId)));

        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + prospectToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/prospects/{id}/tasks", studentId).header("Authorization", "Bearer " + prospectToken))
                .andExpect(status().isForbidden());
        myTasks(prospectToken, null, 0, 25).andExpect(status().isForbidden());
    }

    @Test
    void contactsAndTasksOfAConfirmedStudentAreNotFound() throws Exception {
        Long studentId = createProspect();
        long taskId = taskId(createTask(studentId, preceptorToken, "Llamar", LocalDate.now(), null));
        jdbc.update("update student set onboarding_status = 'CONFIRMADO' where id = ?", studentId);

        registerContact(studentId, preceptorToken, "CALL", "x").andExpect(status().isNotFound());
        mockMvc.perform(get("/prospects/{id}/contacts", studentId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isNotFound());
        createTask(studentId, preceptorToken, "x", LocalDate.now(), null).andExpect(status().isNotFound());
        mockMvc.perform(post("/prospect-tasks/{id}/completion", taskId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void aTaskAssigneeMustBeStaffThatCanServeProspects() throws Exception {
        Long studentId = createProspect();

        createTask(studentId, preceptorToken, "x", LocalDate.now(), newPerson("DOCENTE").getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PROSPECT_ASSIGNEE_NOT_ELIGIBLE"));
        createTask(studentId, preceptorToken, " ", LocalDate.now(), null).andExpect(status().isBadRequest());
    }

    @Test
    void completingATaskTwiceIsIdempotentAndAuditedOnce() throws Exception {
        Long studentId = createProspect();
        long taskId = taskId(createTask(studentId, preceptorToken, "Llamar", LocalDate.now(), null));

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(post("/prospect-tasks/{id}/completion", taskId).header("Authorization", "Bearer " + preceptorToken))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DONE"));
        }

        assertThat(jdbc.queryForObject("select count(*) from audit_log where entity_type = 'PROSPECT_TASK' and entity_id = ? "
                + "and action = 'PROSPECT_TASK_COMPLETED'", Long.class, taskId)).isEqualTo(1L);
        mockMvc.perform(post("/prospect-tasks/{id}/completion", 999_999_999L).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void contactTaskCreationAndCompletionAreAudited() throws Exception {
        Long studentId = createProspect();
        long contactId = objectMapper.readTree(registerContact(studentId, preceptorToken, "CALL", "Llamada")
                .andReturn().getResponse().getContentAsString()).get("id").asLong();
        long taskId = taskId(createTask(studentId, preceptorToken, "Llamar", LocalDate.of(2030, 1, 15), null));
        mockMvc.perform(post("/prospect-tasks/{id}/completion", taskId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk());

        Map<String, Object> contactAudit = jdbc.queryForMap("select action, actor_person_id, after_value from audit_log "
                + "where entity_type = 'PROSPECT_CONTACT' and entity_id = ?", contactId);
        assertThat(contactAudit.get("action")).isEqualTo("PROSPECT_CONTACT_REGISTERED");
        assertThat(contactAudit.get("actor_person_id")).isEqualTo(preceptor.getId());
        assertThat(contactAudit.get("after_value")).isEqualTo("type=CALL,context=ADMISSION");
        List<Map<String, Object>> taskAudit = jdbc.queryForList("select action, before_value, after_value from audit_log "
                + "where entity_type = 'PROSPECT_TASK' and entity_id = ? order by id", taskId);
        assertThat(taskAudit).hasSize(2);
        assertThat(taskAudit.get(0).get("action")).isEqualTo("PROSPECT_TASK_CREATED");
        assertThat(taskAudit.get(0).get("after_value"))
                .isEqualTo("status=OPEN,dueDate=2030-01-15,assigneePersonId=" + preceptor.getId());
        assertThat(taskAudit.get(1).get("action")).isEqualTo("PROSPECT_TASK_COMPLETED");
        assertThat(taskAudit.get(1).get("before_value"))
                .isEqualTo("status=OPEN,dueDate=2030-01-15,assigneePersonId=" + preceptor.getId());
    }

    @Test
    void claimingAProspectWithoutAnAssigneeAssignsItToTheCallerAndAuditsIt() throws Exception {
        Long studentId = createProspect();

        claim(studentId, preceptorToken, 0)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedPersonId").value(preceptor.getId()))
                .andExpect(jsonPath("$.assignedPersonName").value("Persona PRECEPTOR"))
                .andExpect(jsonPath("$.version").value(1));

        Map<String, Object> audit = jdbc.queryForMap("select action, before_value, after_value from audit_log "
                + "where entity_type = 'PROSPECT_FOLLOW_UP' and entity_id = ? and action = 'PROSPECT_CLAIMED'", studentId);
        assertThat(audit.get("before_value")).isEqualTo("stage=NEW,source=null,assignedPersonId=null");
        assertThat(audit.get("after_value")).isEqualTo("stage=NEW,source=null,assignedPersonId=" + preceptor.getId());
    }

    @Test
    void claimingAProspectThatAlreadyHasAnAssigneeIsAConflict() throws Exception {
        Long studentId = createProspect();
        claim(studentId, preceptorToken, 0).andExpect(status().isOk());

        claim(studentId, tokenOf(newPerson("ADMINISTRATIVO")), 1)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROSPECT_ALREADY_ASSIGNED"));
        assertThat(jdbc.queryForObject("select assigned_person_id from prospect_follow_up where student_id = ?", Long.class,
                studentId)).isEqualTo(preceptor.getId());
    }

    @Test
    void claimingWithAStaleVersionIsAConflict() throws Exception {
        Long studentId = createProspect();
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/prospects/{id}/follow-up", studentId).header("Authorization", "Bearer " + preceptorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"stage\":\"CONTACTED\",\"version\":0}"))
                .andExpect(status().isOk());

        claim(studentId, tokenOf(newPerson("ADMINISTRATIVO")), 0)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROSPECT_FOLLOW_UP_STALE"));
    }

    @Test
    void twoPeopleClaimingTheSameProspectAtOnceLeaveExactlyOneWinner() throws Exception {
        Long studentId = createProspect();
        Person first = newPerson("ADMINISTRATIVO");
        Person second = newPerson("PRECEPTOR");
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (Person person : List.of(first, second)) {
                Callable<Integer> attempt = () -> {
                    ready.countDown();
                    go.await();
                    return claim(studentId, tokenOf(person), 0).andReturn().getResponse().getStatus();
                };
                results.add(pool.submit(attempt));
            }
            ready.await();
            go.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : results) {
                statuses.add(result.get());
            }
            assertThat(statuses).containsExactlyInAnyOrder(200, 409);
        } finally {
            pool.shutdownNow();
        }

        Long assigned = jdbc.queryForObject("select assigned_person_id from prospect_follow_up where student_id = ?", Long.class,
                studentId);
        assertThat(assigned).isIn(first.getId(), second.getId());
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'PROSPECT_CLAIMED' and entity_id = ?",
                Long.class, studentId)).isEqualTo(1L);
    }

    @Test
    void completingTheSameTaskAtOnceKeepsASingleCompletion() throws Exception {
        Long studentId = createProspect();
        long taskId = taskId(createTask(studentId, preceptorToken, "Llamar", LocalDate.now(), null));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                Callable<Integer> attempt = () -> {
                    go.await();
                    return mockMvc.perform(post("/prospect-tasks/{id}/completion", taskId)
                            .header("Authorization", "Bearer " + preceptorToken)).andReturn().getResponse().getStatus();
                };
                results.add(pool.submit(attempt));
            }
            go.countDown();
            for (Future<Integer> result : results) {
                assertThat(result.get()).isEqualTo(200);
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(jdbc.queryForObject("select count(*) from audit_log where entity_type = 'PROSPECT_TASK' and entity_id = ? "
                + "and action = 'PROSPECT_TASK_COMPLETED'", Long.class, taskId)).isEqualTo(1L);
    }
}
