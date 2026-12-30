package com.red_escuela.backend.enrollment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.specialist.PlanTransitionApplySettings;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.SlowTest;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SlowTest(reason = "Commits two curriculum plans, a published mapping and several enrollments to verify per student transactions")
@SpringBootTest
@ActiveProfiles("test")
class PlanTransitionBatchApplyControllerTest extends AbstractIntegrationTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 2, 15);
    private static final LocalDate EFFECTIVE_FROM = LocalDate.of(2025, 3, 1);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PlanTransitionApplySettings applySettings;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private CycleTestFixtures fixtures;
    private String administrativeToken;
    private String directorToken;
    private Program program;
    private CurriculumPlan oldPlan;
    private CurriculumPlan newPlan;
    private Subject math;
    private Subject anatomy;
    private Subject biology;
    private Institution institution;
    private SubjectSection mathSection;
    private SubjectSection anatomySection;
    private ProgramCohort oldCohort;
    private final List<ProgramEnrollment> students = new ArrayList<>();
    private long batchId;

    @BeforeEach
    void seedAnApprovedBatch() throws Exception {
        MutableClock.INSTANCE.setDate(TODAY);
        ReflectionTestUtils.setField(applySettings, "applyEnabled", true);
        students.clear();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> seed());
        publishMapping();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            entityManager.find(CurriculumPlan.class, oldPlan.getId()).expire(EFFECTIVE_FROM.minusDays(1), TODAY.plusYears(5));
            entityManager.flush();
            entityManager.find(CurriculumPlan.class, newPlan.getId()).activate();
        });
        batchId = json(perform(post("/plan-transition-batches"), administrativeToken,
                "{\"fromPlanId\":" + oldPlan.getId() + ",\"toPlanId\":" + newPlan.getId() + "}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asLong();
        perform(post("/plan-transition-batches/{id}/preview", batchId), administrativeToken, null)
                .andExpect(status().isOk());
        decideApplyForEveryCandidate();
        submitAndApprove();
    }

    @AfterEach
    void restoreTheFlag() {
        ReflectionTestUtils.setField(applySettings, "applyEnabled", false);
        jdbcTemplate.execute("drop trigger if exists fail_one_transition on enrollment_plan_transition");
    }

    private void seed() {
        fixtures = new CycleTestFixtures(entityManager);
        administrativeToken = tokenWithRole("ADMINISTRATIVO");
        directorToken = tokenWithRole("DIRECTOR");
        program = fixtures.program();
        oldPlan = TestCurriculumPlans.planOf(program);
        oldPlan.changeTotals(3, 20, null);
        newPlan = CurriculumPlan.draftVersionOf(program, oldPlan.getVersionNumber() + 1, "Plan 2025", EFFECTIVE_FROM,
                3, 20, null);
        entityManager.persist(newPlan);
        math = fixtures.subject();
        anatomy = fixtures.subject();
        biology = fixtures.subject();
        entry(oldPlan, math);
        entry(oldPlan, anatomy);
        entry(newPlan, math);
        entry(newPlan, biology);
        institution = new Institution();
        institution.setName("Instituto " + UUID.randomUUID());
        entityManager.persist(institution);
        Term coursingTerm = fixtures.term(2026);
        var cycle = fixtures.programCycle(program, coursingTerm, AcademicOfferingCycleStatus.APPROVED);
        mathSection = fixtures.section(math, coursingTerm, StatusType.ACTIVE, cycle);
        anatomySection = fixtures.section(anatomy, coursingTerm, StatusType.ACTIVE, cycle);
        oldCohort = persistCohort(2022, 3, 1, CohortIntake.FIRST);
        for (int index = 0; index < 3; index++) {
            students.add(enrollment(oldCohort, null, ProgramEnrollmentStatus.ENROLLED));
        }
        coursework(students.get(0), mathSection, EnrollmentStatus.REGULAR);
        coursework(students.get(0), anatomySection, EnrollmentStatus.APPROVED);
        entityManager.flush();
    }

    @Test
    void applyingWithTheFlagOffIsRejectedAndChangesNothing() throws Exception {
        ReflectionTestUtils.setField(applySettings, "applyEnabled", false);

        apply().andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAN_TRANSITION_APPLY_DISABLED"));

        assertThat(planIds()).containsOnly(oldPlan.getId());
        assertThat(transitionCount()).isZero();
        assertThat(batchStatus()).isEqualTo("APPROVED");
    }

    @Test
    void administrativeCannotApply() throws Exception {
        perform(post("/plan-transition-batches/{id}/apply", batchId), administrativeToken, null)
                .andExpect(status().isForbidden());

        assertThat(planIds()).containsOnly(oldPlan.getId());
    }

    @Test
    void applyingTwiceMovesEachStudentOnceAndLeavesApprovalRowsUntouched() throws Exception {
        String approvalsBefore = approvalRows();

        apply().andExpect(status().isOk()).andExpect(jsonPath("$.appliedCount").value(3))
                .andExpect(jsonPath("$.status").value("APPLIED"));
        apply().andExpect(status().isOk()).andExpect(jsonPath("$.appliedCount").value(0))
                .andExpect(jsonPath("$.status").value("APPLIED"));

        assertThat(planIds()).containsOnly(newPlan.getId());
        assertThat(transitionCount()).isEqualTo(3);
        assertThat(approvalRows()).isEqualTo(approvalsBefore);
        assertThat(jdbcTemplate.queryForList("select i.outcome || ':' || i.legacy_prerequisites "
                        + "from enrollment_plan_transition_item i join enrollment_plan_transition t on t.id = i.transition_id "
                        + "where t.program_enrollment_id = ? and i.subject_id in (?, ?) order by i.subject_id", String.class,
                students.get(0).getId(), math.getId(), biology.getId()))
                .containsExactly("LEGACY_FINAL_ALLOWED:true", "TRANSFERRED_APPROVAL:false");
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'ENROLLMENT_PLAN_TRANSITIONED' "
                + "and entity_id in (" + enrollmentIds() + ")", Integer.class)).isEqualTo(3);
    }

    @Test
    void aCandidateWhoseFactsChangedIsSkippedAndTheBatchGoesBackToReview() throws Exception {
        new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                coursework(entityManager.find(ProgramEnrollment.class, students.get(1).getId()),
                        entityManager.find(SubjectSection.class, mathSection.getId()), EnrollmentStatus.REGULAR));

        apply().andExpect(status().isOk()).andExpect(jsonPath("$.appliedCount").value(2))
                .andExpect(jsonPath("$.skippedStaleCount").value(1)).andExpect(jsonPath("$.status").value("IN_REVIEW"));

        assertThat(planIdOf(students.get(1))).isEqualTo(oldPlan.getId());
        assertThat(jdbcTemplate.queryForObject("select decision || ':' || result from plan_transition_candidate "
                + "where batch_id = ? and program_enrollment_id = ?", String.class, batchId, students.get(1).getId()))
                .isEqualTo("PENDING:SKIPPED_STALE");

        perform(post("/plan-transition-batches/{id}/preview", batchId), administrativeToken, null)
                .andExpect(status().isOk());
        assertThat(jdbcTemplate.queryForObject("select count(*) from plan_transition_candidate where batch_id = ? "
                + "and result = 'APPLIED'", Integer.class, batchId)).isEqualTo(2);
    }

    @Test
    void aFailingStudentIsRolledBackAndDoesNotStopTheRest() throws Exception {
        long failing = students.get(1).getId();
        jdbcTemplate.execute("create or replace function fail_one_transition() returns trigger language plpgsql as $$ "
                + "begin if new.program_enrollment_id = " + failing + " then raise exception 'boom'; end if; "
                + "return new; end $$");
        jdbcTemplate.execute("create trigger fail_one_transition before insert on enrollment_plan_transition "
                + "for each row execute function fail_one_transition()");

        apply().andExpect(status().isOk()).andExpect(jsonPath("$.appliedCount").value(2))
                .andExpect(jsonPath("$.failedCount").value(1)).andExpect(jsonPath("$.status").value("APPROVED"));

        assertThat(planIdOf(students.get(1))).isEqualTo(oldPlan.getId());
        assertThat(planIdOf(students.get(2))).isEqualTo(newPlan.getId());
        jdbcTemplate.execute("drop trigger fail_one_transition on enrollment_plan_transition");

        apply().andExpect(status().isOk()).andExpect(jsonPath("$.appliedCount").value(1))
                .andExpect(jsonPath("$.status").value("APPLIED"));
    }

    @Test
    void aSingleCandidateCanBeAppliedWithoutTouchingTheOthers() throws Exception {
        long candidateId = jdbcTemplate.queryForObject("select id from plan_transition_candidate where batch_id = ? "
                + "and program_enrollment_id = ?", Long.class, batchId, students.get(2).getId());

        perform(post("/plan-transition-batches/{id}/candidates/{candidateId}/apply", batchId, candidateId),
                directorToken, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.appliedCount").value(1))
                .andExpect(jsonPath("$.status").value("APPROVED"));

        assertThat(planIdOf(students.get(2))).isEqualTo(newPlan.getId());
        assertThat(planIdOf(students.get(0))).isEqualTo(oldPlan.getId());
        assertThat(transitionCount()).isEqualTo(1);
    }

    @Test
    void aBatchThatIsNotApprovedCannotBeApplied() throws Exception {
        jdbcTemplate.update("update plan_transition_batch set status = 'IN_REVIEW' where id = ?", batchId);

        apply().andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_TRANSITION_BATCH_NOT_APPROVED"));
    }

    @Test
    void aBatchBoundToAMappingThatIsNoLongerPublishedIsRejectedOnEveryStep() throws Exception {
        jdbcTemplate.update("update curriculum_plan_mapping set status = 'DRAFT', published_by_id = null, "
                + "published_at = null where from_plan_id = ?", oldPlan.getId());

        apply().andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAN_MAPPING_NOT_PUBLISHED"));
        jdbcTemplate.update("update plan_transition_batch set status = 'SUBMITTED' where id = ?", batchId);
        perform(post("/plan-transition-batches/{id}/approve", batchId), directorToken, null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAN_MAPPING_NOT_PUBLISHED"));
        jdbcTemplate.update("update plan_transition_batch set status = 'IN_REVIEW' where id = ?", batchId);
        perform(post("/plan-transition-batches/{id}/submit", batchId), administrativeToken, null)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PLAN_MAPPING_NOT_PUBLISHED"));
        assertThat(planIds()).containsOnly(oldPlan.getId());
    }

    private void decideApplyForEveryCandidate() throws Exception {
        List<Long> candidateIds = jdbcTemplate.queryForList(
                "select id from plan_transition_candidate where batch_id = ?", Long.class, batchId);
        perform(put("/plan-transition-batches/{id}/decisions", batchId), administrativeToken,
                "{\"candidateIds\":" + candidateIds + ",\"decision\":\"APPLY\",\"reason\":\"Acordado\"}")
                .andExpect(status().isOk());
    }

    private void submitAndApprove() throws Exception {
        perform(post("/plan-transition-batches/{id}/submit", batchId), administrativeToken, null)
                .andExpect(status().isOk());
        perform(post("/plan-transition-batches/{id}/approve", batchId), directorToken, null)
                .andExpect(status().isOk());
    }

    private ResultActions apply() throws Exception {
        return perform(post("/plan-transition-batches/{id}/apply", batchId), directorToken, null);
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        request.header("Authorization", token);
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(request);
    }

    private List<Long> planIds() {
        return jdbcTemplate.queryForList("select plan_id from program_enrollment where id in (" + enrollmentIds() + ")",
                Long.class);
    }

    private long planIdOf(ProgramEnrollment enrollment) {
        return jdbcTemplate.queryForObject("select plan_id from program_enrollment where id = ?", Long.class,
                enrollment.getId());
    }

    private String enrollmentIds() {
        return students.stream().map(student -> String.valueOf(student.getId()))
                .collect(java.util.stream.Collectors.joining(","));
    }

    private int transitionCount() {
        return jdbcTemplate.queryForObject("select count(*) from enrollment_plan_transition where batch_id = ?",
                Integer.class, batchId);
    }

    private String batchStatus() {
        return jdbcTemplate.queryForObject("select status from plan_transition_batch where id = ?", String.class, batchId);
    }

    private String approvalRows() {
        String coursework = jdbcTemplate.queryForList("select row_to_json(s)::text from subject_section_enrollment s "
                + "where program_enrollment_id in (" + enrollmentIds() + ") order by id", String.class).toString();
        String equivalences = jdbcTemplate.queryForList("select row_to_json(e)::text from subject_equivalence e "
                + "where program_enrollment_id in (" + enrollmentIds() + ") order by id", String.class).toString();
        return coursework + equivalences;
    }

    private void publishMapping() throws Exception {
        String draft = mockMvc.perform(post("/curriculum-plans/{id}/mappings", newPlan.getId())
                        .header("Authorization", administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long mappingId = json(draft).get("id").asLong();
        String rows = "{\"items\":["
                + "{\"fromSubjectId\":" + math.getId() + ",\"toSubjectId\":" + math.getId()
                + ",\"kind\":\"SAME\",\"proposed\":false,\"carryRegularity\":true},"
                + "{\"fromSubjectId\":" + anatomy.getId() + ",\"toSubjectId\":" + biology.getId()
                + ",\"kind\":\"REPLACED\",\"proposed\":false,\"approvalTransfer\":true,\"carryRegularity\":false}]}";
        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId)
                        .header("Authorization", administrativeToken).contentType(MediaType.APPLICATION_JSON)
                        .content(rows))
                .andExpect(status().isOk());
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId)
                        .header("Authorization", administrativeToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId)
                        .header("Authorization", directorToken))
                .andExpect(status().isOk());
    }

    private JsonNode json(String body) {
        return objectMapper.readTree(body);
    }

    private void entry(CurriculumPlan plan, Subject subject) {
        ProgramSubject entry = new ProgramSubject();
        entry.setProgram(plan.getProgram());
        entry.setPlan(plan);
        entry.setSubject(subject);
        entry.setCredits(10);
        entry.setCurricularYear(1);
        entry.setStatus(StatusType.ACTIVE);
        entityManager.persist(entry);
    }

    private ProgramCohort persistCohort(int year, int month, int day, CohortIntake intake) {
        Term term = fixtures.term(year);
        ProgramCohort cohort = new ProgramCohort();
        cohort.markOpened(LocalDateTime.of(2000, 1, 1, 0, 0));
        cohort.setProgramId(program.getId());
        cohort.setTermId(term.getId());
        cohort.setPlan(oldPlan);
        cohort.setIntake(intake);
        cohort.setAdmissionStart(LocalDate.of(year, month, day).minusDays(60));
        cohort.setAdmissionEnd(LocalDate.of(year, month, day).minusDays(10));
        cohort.setCursadaStart(LocalDate.of(year, month, day));
        cohort.setCreatedBy(fixtures.person());
        entityManager.persist(cohort);
        return cohort;
    }

    private ProgramEnrollment enrollment(ProgramCohort cohort, Integer entryYear, ProgramEnrollmentStatus status) {
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setPlan(oldPlan);
        enrollment.setProgramCohort(cohort);
        enrollment.setEntryYear(entryYear);
        enrollment.setStatus(status);
        enrollment.setEnrollmentDate(LocalDateTime.of(2022, 3, 1, 10, 0));
        if (status == ProgramEnrollmentStatus.WITHDRAWN) {
            enrollment.setWithdrawalEffectiveDate(LocalDate.of(2024, 6, 1));
        }
        if (status == ProgramEnrollmentStatus.COMPLETED) {
            enrollment.setCompletionDate(LocalDateTime.of(2025, 12, 1, 10, 0));
        }
        entityManager.persist(enrollment);
        return enrollment;
    }

    private void coursework(ProgramEnrollment programEnrollment, SubjectSection section, EnrollmentStatus status) {
        SubjectSectionEnrollment sectionEnrollment = new SubjectSectionEnrollment();
        sectionEnrollment.setStudent(programEnrollment.getStudent());
        sectionEnrollment.setProgramEnrollment(programEnrollment);
        sectionEnrollment.setSubjectSection(section);
        sectionEnrollment.setStatus(status);
        sectionEnrollment.setEnrolledAt(LocalDateTime.of(2026, 3, 10, 10, 0));
        sectionEnrollment.setAttemptNumber(1);
        entityManager.persist(sectionEnrollment);
    }

    private Person person(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("transition-" + roleName.toLowerCase() + "-" + UUID.randomUUID());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        return person;
    }

    private String tokenWithRole(String roleName) {
        Person person = person(roleName);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }
}
