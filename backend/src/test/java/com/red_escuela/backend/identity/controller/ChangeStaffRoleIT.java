package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.containsInAnyOrder;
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
                .andExpect(jsonPath("$.roles[0]").value("SUBDIRECTOR"));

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
        mockMvc.perform(get("/staff/role-change-impact").param("fromRoles", "DOCENTE").param("toRoles", "PRECEPTOR")
                        .param("personId", teacher.getId().toString()).header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.teachingAssignmentCount").value(1))
                .andExpect(jsonPath("$.teachingAssignments[0].kind").value("COMMISSION"))
                .andExpect(jsonPath("$.teachingAssignments[0].referenceId").value(section.getId()));

        assertThat(roleNames(teacher)).containsExactly("DOCENTE");
    }

    @Test
    void teacherWithOpenClosureReportOfAnInactiveCommissionCannotChangeRole() throws Exception {
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");
        SubjectSection section = assignToInactiveSection(teacher);
        CommissionClosure closure = persistClosure(section, ClosureStatus.REOPENED);

        mockMvc.perform(changeRole(director, teacher.getId(), "PRECEPTOR", "Pase a preceptoría"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STAFF_HAS_ACTIVE_TEACHING_ASSIGNMENTS"));
        mockMvc.perform(impactOf(director, teacher))
                .andExpect(jsonPath("$.teachingAssignmentCount").value(1))
                .andExpect(jsonPath("$.teachingAssignments[0].kind").value("OPEN_CLOSURE_REPORT"))
                .andExpect(jsonPath("$.teachingAssignments[0].referenceId").value(closure.getId()));
    }

    @Test
    void teacherInTheTribunalOfAFutureExamBoardCannotChangeRole() throws Exception {
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");
        ExamBoard board = persistBoardWithTribunal(teacher, LocalDateTime.now().plusDays(10));

        mockMvc.perform(changeRole(director, teacher.getId(), "PRECEPTOR", "Pase a preceptoría"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STAFF_HAS_ACTIVE_TEACHING_ASSIGNMENTS"));
        mockMvc.perform(impactOf(director, teacher))
                .andExpect(jsonPath("$.teachingAssignmentCount").value(1))
                .andExpect(jsonPath("$.teachingAssignments[0].kind").value("EXAM_BOARD"))
                .andExpect(jsonPath("$.teachingAssignments[0].referenceId").value(board.getId()));
    }

    @Test
    void closedClosureReportAndPastExamBoardDoNotBlockTheChange() throws Exception {
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");
        SubjectSection section = assignToInactiveSection(teacher);
        persistClosure(section, ClosureStatus.CLOSED);
        persistBoardWithTribunal(teacher, LocalDateTime.now().minusDays(10));

        mockMvc.perform(impactOf(director, teacher))
                .andExpect(jsonPath("$.teachingAssignmentCount").value(0));
        mockMvc.perform(changeRole(director, teacher.getId(), "PRECEPTOR", "Pase a preceptoría"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("PRECEPTOR"));
    }

    private MockHttpServletRequestBuilder impactOf(Person actor, Person teacher) {
        return get("/staff/role-change-impact").param("fromRoles", "DOCENTE").param("toRoles", "PRECEPTOR")
                .param("personId", teacher.getId().toString()).header("Authorization", bearer(actor));
    }

    private Instructor instructorOf(Person teacher) {
        List<Instructor> existing = entityManager
                .createQuery("select i from Instructor i where i.person.id = :personId", Instructor.class)
                .setParameter("personId", teacher.getId()).getResultList();
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        Instructor instructor = new Instructor();
        instructor.setPerson(teacher);
        entityManager.persist(instructor);
        return instructor;
    }

    private SubjectSection assignToInactiveSection(Person teacher) {
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        SubjectSection section = fixtures.section(fixtures.subject(), fixtures.term(2060 + (int) (System.nanoTime() % 30)),
                StatusType.INACTIVE, null);
        fixtures.assignLead(section, instructorOf(teacher));
        entityManager.flush();
        return section;
    }

    private CommissionClosure persistClosure(SubjectSection section, ClosureStatus closureStatus) {
        CommissionClosure closure = CommissionClosure.builder().sectionKind(SectionKind.PROGRAM)
                .sectionId(section.getId()).status(closureStatus)
                .reportNumber("ACTA-1").book("Libro 1").folio("1").closedById(person("DIRECTOR").getId())
                .closedAt(LocalDateTime.now()).build();
        entityManager.persist(closure);
        entityManager.flush();
        return closure;
    }

    private ExamBoard persistBoardWithTribunal(Person teacher, LocalDateTime examDate) {
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        ExamBoard board = new ExamBoard();
        board.setSubject(fixtures.subject());
        board.setTerm(fixtures.term(2060 + (int) (System.nanoTime() % 30)));
        board.setExamDate(examDate);
        board.setStatus(ExamBoardStatus.SCHEDULED);
        entityManager.persist(board);
        ExamBoardInstructor member = new ExamBoardInstructor();
        member.setExamBoard(board);
        member.setInstructor(instructorOf(teacher));
        entityManager.persist(member);
        entityManager.flush();
        return board;
    }

    @Test
    void teacherWithoutAssignmentsChangesRole() throws Exception {
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");

        mockMvc.perform(changeRole(director, teacher.getId(), "PRECEPTOR", "Pase a preceptoría"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("PRECEPTOR"));
    }

    @Test
    void changeStaffRolePermissionIsFixedToDirectorAndGrantedOnlyToTheDirectorRow() {
        assertThat(jdbc.queryForObject("select fixed_to_director from permission where code = 'identity.change_staff_role'",
                Boolean.class)).isTrue();
        assertThat(grantedRoles("identity.change_staff_role")).containsExactly("DIRECTOR");
    }

    private List<String> grantedRoles(String permissionCode) {
        return jdbc.queryForList("select rp.role from role_permission rp join permission p on p.id = rp.permission_id where p.code = ?",
                String.class, permissionCode);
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
                .andExpect(jsonPath("$.roles[0]").value("DOCENTE"));
        mockMvc.perform(changeRole(director, preceptor.getId(), "ADMINISTRATIVO", "Ascenso"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[0]").value("ADMINISTRATIVO"));

        assertThat(roleNames(administrative)).containsExactly("DOCENTE");
        assertThat(roleNames(preceptor)).containsExactly("ADMINISTRATIVO");
    }

    @Test
    void teacherWithAssignmentsCanGainASecondRoleKeepingTheTeachingOne() throws Exception {
        Person director = person("DIRECTOR");
        Person teacher = person("DOCENTE");

        mockMvc.perform(changeRole(director, teacher.getId(), "DOCENTE,PRECEPTOR", "Suma preceptoría"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(2))
                .andExpect(jsonPath("$.roles", containsInAnyOrder("DOCENTE", "PRECEPTOR")));
    }

    @Test
    void emptyRoleSetReturnsBadRequest() throws Exception {
        Person director = person("DIRECTOR");
        Person target = person("ADMINISTRATIVO");

        mockMvc.perform(put("/staff/" + target.getId() + "/roles")
                        .header("Authorization", bearer(director))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[],\"reason\":\"Sin roles\"}"))
                .andExpect(status().isBadRequest());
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

        mockMvc.perform(get("/staff/role-change-impact").param("fromRoles", "ADMINISTRATIVO").param("toRoles", "SUBDIRECTOR")
                        .header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fromRoles[0]").value("ADMINISTRATIVO"))
                .andExpect(jsonPath("$.toRoles[0]").value("SUBDIRECTOR"))
                .andExpect(jsonPath("$.gainedPermissions.length()").value(toCodes.stream().filter(code -> !fromCodes.contains(code)).count()))
                .andExpect(jsonPath("$.lostPermissions.length()").value(fromCodes.stream().filter(code -> !toCodes.contains(code)).count()));
    }

    @Test
    void impactRejectsNonStaffRoleAndNonDirector() throws Exception {
        mockMvc.perform(get("/staff/role-change-impact").param("fromRoles", "ADMINISTRATIVO").param("toRoles", "DIRECTOR")
                        .header("Authorization", bearer(person("DIRECTOR"))))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/staff/role-change-impact").param("fromRoles", "ADMINISTRATIVO").param("toRoles", "SUBDIRECTOR")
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
        return put("/staff/" + targetId + "/roles")
                .header("Authorization", bearer(actor))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"roles\":[\"" + role.replace(",", "\",\"") + "\"],\"reason\":\"" + reason + "\"}");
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
