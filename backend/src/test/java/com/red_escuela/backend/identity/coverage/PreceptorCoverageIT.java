package com.red_escuela.backend.identity.coverage;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.planning.TestTemplateTerms;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Tag("integration")
class PreceptorCoverageIT extends AbstractIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Autowired private TransactionTemplate transactions;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PermissionSnapshotCache permissionCache;

    private Person director;
    private Person administrative;
    private Person destination;
    private Person withdrawn;

    @BeforeEach
    void seed() {
        director = person("DIRECTOR", StatusType.ACTIVE);
        administrative = person("ADMINISTRATIVO", StatusType.ACTIVE);
        destination = person("PRECEPTOR", StatusType.ACTIVE);
        withdrawn = person("PRECEPTOR", StatusType.INACTIVE);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from preceptor_assignment");
        jdbc.update("delete from audit_log where entity_type in ('PRECEPTOR_ASSIGNMENT') or action = 'PRECEPTOR_ASSIGNED' and entity_type = 'PERSON'");
        permissionCache.invalidate();
    }

    @Test
    void listShowsOnlyTargetsWhoseEveryPreceptorIsInactive() throws Exception {
        SubjectSection orphanOnly = programSection();
        SubjectSection withActive = programSection();
        SubjectSection withoutAnyone = programSection();
        assign(withdrawn, orphanOnly.getId(), null, null, null);
        assign(withdrawn, withActive.getId(), null, null, null);
        assign(destination, withActive.getId(), null, null, null);

        mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].kind").value("SUBJECT_SECTION"))
                .andExpect(jsonPath("$.items[0].targetId").value(orphanOnly.getId()))
                .andExpect(jsonPath("$.items[0].status").value("WITHOUT_ACTIVE_PRECEPTOR"))
                .andExpect(jsonPath("$.items[0].previousHolders[0].personId").value(withdrawn.getId()))
                .andExpect(jsonPath("$.items[0].previousHolders[0].personName").value(withdrawn.getName() + " " + withdrawn.getLastname()));
        assertThat(withoutAnyone.getId()).isNotNull();
    }

    @Test
    void listCarriesTheStudentCountTheSectionCodeAndTheLatestWithdrawalDateOfThePreviousHolder() throws Exception {
        SubjectSection section = programSection();
        assign(withdrawn, section.getId(), null, null, null);
        jdbc.update("update subject_section set code = ? where id = ?", "COM-" + section.getId(), section.getId());
        jdbc.update("insert into audit_log (occurred_at, action, entity_type, entity_id) values (?, 'STAFF_WITHDRAWN', 'PERSON', ?)",
                java.time.LocalDateTime.of(2026, 11, 3, 10, 0), withdrawn.getId());
        jdbc.update("insert into audit_log (occurred_at, action, entity_type, entity_id) values (?, 'STAFF_WITHDRAWN', 'PERSON', ?)",
                java.time.LocalDateTime.of(2026, 12, 4, 15, 30), withdrawn.getId());

        try {
            mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(director)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items[0].studentCount").value(0))
                    .andExpect(jsonPath("$.items[0].code").value("COM-" + section.getId()))
                    .andExpect(jsonPath("$.items[0].previousHolders[0].withdrawnAt").value("2026-12-04T15:30:00"));
        } finally {
            jdbc.update("delete from audit_log where action = 'STAFF_WITHDRAWN' and entity_type = 'PERSON' and entity_id = ?", withdrawn.getId());
        }
    }

    @Test
    void thePreviousHolderHasNoWithdrawalDateWhenTheAuditHasNoRecordOfIt() throws Exception {
        assign(withdrawn, programSection().getId(), null, null, null);

        mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].previousHolders[0].withdrawnAt").doesNotExist());
    }

    @Test
    void listCoversSectionsCoursesAndCohortsAndFiltersByKindAndSearch() throws Exception {
        CourseSubjectSection courseSection = courseSection();
        Course course = courseSection.getCourseSubject().getCourse();
        ProgramCohort cohort = cohort();
        SubjectSection programSection = programSection();
        assign(withdrawn, null, courseSection.getId(), null, null);
        assign(withdrawn, null, null, cohort.getId(), null);
        assign(withdrawn, null, null, null, course.getId());
        assign(withdrawn, programSection.getId(), null, null, null);

        mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(administrative)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4));
        mockMvc.perform(get("/preceptor-coverage/uncovered").param("kind", "PROGRAM_COHORT").header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].targetId").value(cohort.getId()))
                .andExpect(jsonPath("$.items[0].context").value("Segundo ingreso"));
        mockMvc.perform(get("/preceptor-coverage/uncovered").param("kind", "COURSE").header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].name").value(course.getName()));
        mockMvc.perform(get("/preceptor-coverage/uncovered").param("kind", "COURSE_SECTION").param("search", courseSection.getName().toUpperCase())
                        .header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/preceptor-coverage/uncovered").param("search", withdrawn.getLastname()).header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.totalElements").value(4));
        mockMvc.perform(get("/preceptor-coverage/uncovered").param("search", "no-existe-" + System.nanoTime()).header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void listPaginatesAndTheReplacementStatusFilterIsEmptyForNow() throws Exception {
        for (int i = 0; i < 3; i++) {
            assign(withdrawn, programSection().getId(), null, null, null);
        }

        mockMvc.perform(get("/preceptor-coverage/uncovered").param("size", "2").param("page", "1").header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items.length()").value(1));
        mockMvc.perform(get("/preceptor-coverage/uncovered").param("status", "WITH_ACTIVE_REPLACEMENT").header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void reassignMovesEveryTargetToTheDestinationAndAuditsEachElementAndTheBatch() throws Exception {
        SubjectSection program = programSection();
        CourseSubjectSection courseSection = courseSection();
        ProgramCohort cohort = cohort();
        Long courseId = courseSection.getCourseSubject().getCourse().getId();
        assign(withdrawn, program.getId(), null, null, null);
        assign(withdrawn, null, courseSection.getId(), null, null);
        assign(withdrawn, null, null, cohort.getId(), null);
        assign(withdrawn, null, null, null, courseId);

        mockMvc.perform(reassign(administrative, destination.getId(),
                        target("SUBJECT_SECTION", program.getId()), target("COURSE_SECTION", courseSection.getId()),
                        target("PROGRAM_COHORT", cohort.getId()), target("COURSE", courseId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reassignedCount").value(4))
                .andExpect(jsonPath("$.alreadyAssignedCount").value(0))
                .andExpect(jsonPath("$.items[0].outcome").value("REASSIGNED"))
                .andExpect(jsonPath("$.items[0].replacedPersonIds[0]").value(withdrawn.getId()));

        assertThat(count("select count(*) from preceptor_assignment where person_id = ?", destination.getId())).isEqualTo(4);
        assertThat(count("select count(*) from preceptor_assignment where person_id = ?", withdrawn.getId())).isZero();
        assertThat(auditCount("PRECEPTOR_ASSIGNED")).isEqualTo(4);
        assertThat(auditCount("PRECEPTOR_UNASSIGNED")).isEqualTo(4);
        assertThat(jdbc.queryForObject("select after_value from audit_log where action = 'PRECEPTOR_ASSIGNED' and entity_type = 'PERSON'", String.class))
                .isEqualTo("batch;targets=4;reassigned=4;already=0");
        assertThat(jdbc.queryForObject("select entity_id from audit_log where action = 'PRECEPTOR_ASSIGNED' and entity_type = 'PERSON'", Long.class))
                .isEqualTo(destination.getId());
        assertThat(jdbc.queryForObject("select actor_person_id from audit_log where action = 'PRECEPTOR_ASSIGNED' and entity_type = 'PERSON'", Long.class))
                .isEqualTo(administrative.getId());
        mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void reassignIsAllOrNothingWhenTheLastTargetCannotBeApplied() throws Exception {
        SubjectSection first = programSection();
        SubjectSection second = programSection();
        SubjectSection covered = programSection();
        assign(withdrawn, first.getId(), null, null, null);
        assign(withdrawn, second.getId(), null, null, null);
        assign(withdrawn, covered.getId(), null, null, null);
        assign(person("PRECEPTOR", StatusType.ACTIVE), covered.getId(), null, null, null);

        mockMvc.perform(reassign(director, destination.getId(), target("SUBJECT_SECTION", first.getId()),
                        target("SUBJECT_SECTION", second.getId()), target("SUBJECT_SECTION", covered.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_TARGET_NOT_UNCOVERED"))
                .andExpect(jsonPath("$.details.targetId").value(covered.getId()));

        assertThat(count("select count(*) from preceptor_assignment where person_id = ?", destination.getId())).isZero();
        assertThat(count("select count(*) from preceptor_assignment where person_id = ?", withdrawn.getId())).isEqualTo(3);
        assertThat(auditCount("PRECEPTOR_ASSIGNED")).isZero();
        assertThat(auditCount("PRECEPTOR_UNASSIGNED")).isZero();
        assertThat(count("select count(*) from audit_log where action = 'PRECEPTOR_ASSIGNED' and entity_type = 'PERSON'")).isZero();
    }

    @Test
    void reassignRejectsAnUnknownTarget() throws Exception {
        mockMvc.perform(reassign(director, destination.getId(), target("COURSE", 999_999_999L)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_TARGET_NOT_UNCOVERED"));
    }

    @Test
    void reassignReportsWithoutErrorWhenTheDestinationAlreadyHasTheTargetAndNeverDuplicates() throws Exception {
        SubjectSection held = programSection();
        SubjectSection orphan = programSection();
        assign(destination, held.getId(), null, null, null);
        assign(withdrawn, orphan.getId(), null, null, null);

        MockHttpServletRequestBuilder request = reassign(director, destination.getId(),
                target("SUBJECT_SECTION", held.getId()), target("SUBJECT_SECTION", orphan.getId()));
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reassignedCount").value(1))
                .andExpect(jsonPath("$.alreadyAssignedCount").value(1))
                .andExpect(jsonPath("$.items[0].outcome").value("ALREADY_ASSIGNED"))
                .andExpect(jsonPath("$.items[1].outcome").value("REASSIGNED"));
        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reassignedCount").value(0))
                .andExpect(jsonPath("$.alreadyAssignedCount").value(2));

        assertThat(count("select count(*) from preceptor_assignment where person_id = ?", destination.getId())).isEqualTo(2);
        assertThat(auditCount("PRECEPTOR_ASSIGNED")).isEqualTo(1);
    }

    @Test
    void reassignIgnoresDuplicatedTargetsInTheSameRequest() throws Exception {
        SubjectSection section = programSection();
        assign(withdrawn, section.getId(), null, null, null);

        mockMvc.perform(reassign(director, destination.getId(), target("SUBJECT_SECTION", section.getId()),
                        target("SUBJECT_SECTION", section.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reassignedCount").value(1))
                .andExpect(jsonPath("$.items.length()").value(1));
        assertThat(count("select count(*) from preceptor_assignment where subject_section_id = ?", section.getId())).isEqualTo(1);
    }

    @Test
    void reassignRejectsADestinationThatIsInactiveNotAPreceptorOrMissing() throws Exception {
        SubjectSection section = programSection();
        assign(withdrawn, section.getId(), null, null, null);
        Person teacher = person("DOCENTE", StatusType.ACTIVE);
        Person inactivePreceptor = person("PRECEPTOR", StatusType.INACTIVE);

        for (Long invalidId : List.of(teacher.getId(), inactivePreceptor.getId(), 999_999_999L)) {
            mockMvc.perform(reassign(director, invalidId, target("SUBJECT_SECTION", section.getId())))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_DESTINATION_INVALID"));
        }

        assertThat(count("select count(*) from preceptor_assignment where person_id = ?", withdrawn.getId())).isEqualTo(1);
        assertThat(auditCount("PRECEPTOR_ASSIGNED")).isZero();
    }

    @Test
    void reassignRejectsABatchOverTheLimitAndAnEmptyBatch() throws Exception {
        MockHttpServletRequestBuilder tooLarge = post("/preceptor-coverage/reassign").contentType(MediaType.APPLICATION_JSON)
                .content(bodyWithTargetCount(201)).header("Authorization", bearer(director));
        mockMvc.perform(tooLarge)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_BATCH_TOO_LARGE"));
        mockMvc.perform(reassign(director, destination.getId()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyDirectorAndAdministrativeCanUseTheEndpoints() throws Exception {
        SubjectSection section = programSection();
        assign(withdrawn, section.getId(), null, null, null);
        Person subdirector = person("SUBDIRECTOR", StatusType.ACTIVE);
        Person dual = personWithRoles("SUBDIRECTOR", "ADMINISTRATIVO");

        for (Person denied : List.of(subdirector, dual, person("PRECEPTOR", StatusType.ACTIVE),
                person("DOCENTE", StatusType.ACTIVE), person("ALUMNO", StatusType.ACTIVE))) {
            mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(denied)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(reassign(denied, destination.getId(), target("SUBJECT_SECTION", section.getId())))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/preceptor-coverage/uncovered")).andExpect(status().isUnauthorized());
        assertThat(count("select count(*) from preceptor_assignment where person_id = ?", withdrawn.getId())).isEqualTo(1);
    }

    @Test
    void theSubdirectorStaysDeniedWhenAcademicstructureIsEnforcedAndAdministrativeHoldsTheGrant() throws Exception {
        permissionCache.invalidate();

        mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(administrative)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(person("SUBDIRECTOR", StatusType.ACTIVE))))
                .andExpect(status().isForbidden());
    }

    @Test
    void removingTheGrantFromAdministrativeBlocksItWhenEnforced() throws Exception {
        jdbc.update("delete from role_permission where role = 'ADMINISTRATIVO' and permission_id = (select id from permission where code = 'academicstructure.manage_preceptor_coverage')");
        permissionCache.invalidate();
        try {
            mockMvc.perform(get("/preceptor-coverage/uncovered").header("Authorization", bearer(administrative)))
                    .andExpect(status().isForbidden());
        } finally {
            jdbc.update("insert into role_permission (role, permission_id) select 'ADMINISTRATIVO', id from permission where code = 'academicstructure.manage_preceptor_coverage'");
        }
    }

    private MockHttpServletRequestBuilder reassign(Person actor, Long preceptorId, String... targets) {
        return post("/preceptor-coverage/reassign").contentType(MediaType.APPLICATION_JSON)
                .content("{\"preceptorId\":" + preceptorId + ",\"targets\":[" + String.join(",", targets) + "]}")
                .header("Authorization", bearer(actor));
    }

    private String bodyWithTargetCount(int count) {
        StringBuilder targets = new StringBuilder();
        for (int i = 1; i <= count; i++) {
            targets.append(i > 1 ? "," : "").append(target("COURSE", (long) i));
        }
        return "{\"preceptorId\":" + destination.getId() + ",\"targets\":[" + targets + "]}";
    }

    private String target(String kind, Long targetId) {
        return "{\"kind\":\"" + kind + "\",\"targetId\":" + targetId + "}";
    }

    private String bearer(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private void assign(Person preceptor, Long subjectSectionId, Long courseSectionId, Long programCohortId, Long courseId) {
        jdbc.update("insert into preceptor_assignment (person_id, subject_section_id, course_section_id, program_cohort_id, course_id, created_by) values (?, ?, ?, ?, ?, ?)",
                preceptor.getId(), subjectSectionId, courseSectionId, programCohortId, courseId, director.getId());
    }

    private long count(String sql, Object... args) {
        return jdbc.queryForObject(sql, Long.class, args);
    }

    private long auditCount(String action) {
        return count("select count(*) from audit_log where action = '" + action + "' and entity_type = 'PRECEPTOR_ASSIGNMENT'");
    }

    private <T> T inTransaction(Supplier<T> work) {
        return transactions.execute(status -> work.get());
    }

    private Person person(String roleName, StatusType status) {
        return personWithRoles(status, roleName);
    }

    private Person personWithRoles(String... roleNames) {
        return personWithRoles(StatusType.ACTIVE, roleNames);
    }

    private Person personWithRoles(StatusType status, String... roleNames) {
        return inTransaction(() -> {
            String key = "pc" + System.nanoTime() + SEQUENCE.incrementAndGet();
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname(key);
            person.setUsername(key);
            person.setEmail(key + "@example.com");
            person.setAddress(address);
            person.setStatus(status);
            for (String roleName : roleNames) {
                person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
            }
            entityManager.persist(person);
            entityManager.flush();
            return person;
        });
    }

    private Term newTerm() {
        return new CycleTestFixtures(entityManager).term(2030 + SEQUENCE.incrementAndGet());
    }

    private SubjectSection programSection() {
        return inTransaction(() -> {
            CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
            return fixtures.section(fixtures.subject(), newTerm(), StatusType.ACTIVE, null);
        });
    }

    private CourseSubjectSection courseSection() {
        return inTransaction(() -> {
            Term term = newTerm();
            Course course = new Course();
            course.setName("Curso " + System.nanoTime());
            course.setTerm(term);
            course.setIsActive(StatusType.ACTIVE);
            entityManager.persist(course);
            CourseSubject module = new CourseSubject();
            module.setCourse(course);
            module.setName("Modulo");
            entityManager.persist(module);
            CourseSubjectSection section = new CourseSubjectSection();
            section.setName("Comision " + System.nanoTime());
            section.setCourseSubject(module);
            section.setTerm(term);
            section.setCapacity(20);
            section.setStatus(StatusType.ACTIVE);
            entityManager.persist(section);
            entityManager.flush();
            return section;
        });
    }

    private ProgramCohort cohort() {
        return inTransaction(() -> {
            Program program = new Program();
            program.setName("Carrera cobertura " + System.nanoTime());
            program.setTotalYears(3);
            program.setTotalCreditsRequired(0);
            entityManager.persist(program);
            Term term = TermFixtures.newTerm();
            term.setYear(2030 + SEQUENCE.incrementAndGet());
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            ProgramYearBillingTemplate template = new ProgramYearBillingTemplate();
            template.setProgram(program);
            template.setTerm(term);
            TestTemplateTerms.setRecurringFeeInvoicesCount(template, 10);
            template.setCreatedByPersonId(entityManager.find(Person.class, director.getId()).getId());
            entityManager.persist(template);
            TestTemplateTerms.publish(entityManager, template);
            ProgramCohort cohort = new ProgramCohort();
            cohort.setTemplateId(template.getId());
            cohort.setProgramId(program.getId());
            cohort.setTermId(term.getId());
            cohort.setIntake(CohortIntake.SECOND);
            cohort.setAdmissionStart(LocalDate.now().minusDays(30));
            cohort.setAdmissionEnd(LocalDate.now().plusDays(30));
            cohort.setCursadaStart(LocalDate.now());
            cohort.setCreatedBy(entityManager.find(Person.class, director.getId()));
            entityManager.persist(cohort);
            entityManager.flush();
            return cohort;
        });
    }
}
