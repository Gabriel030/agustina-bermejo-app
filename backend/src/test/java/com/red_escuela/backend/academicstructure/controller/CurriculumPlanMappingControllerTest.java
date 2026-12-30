package com.red_escuela.backend.academicstructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectEquivalence;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import com.red_escuela.backend.config.TestSubjectCodes;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CurriculumPlanMappingControllerTest extends AbstractIntegrationTest {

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

    private String staffToken;
    private String directorToken;
    private CurriculumPlan oldPlan;
    private CurriculumPlan newPlan;
    private Subject anatomy;
    private Subject math;
    private Subject biology;
    private ProgramEnrollment enrollment;

    @BeforeEach
    void seedTwoPlans() {
        staffToken = tokenWithRole("ADMINISTRATIVO");
        directorToken = tokenWithRole("DIRECTOR");
        Program program = new Program();
        program.setName("Enfermería " + UUID.randomUUID());
        program.setStatus(StatusType.ACTIVE);
        program.setTotalYears(3);
        entityManager.persist(program);
        oldPlan = TestCurriculumPlans.planOf(program);
        oldPlan.changeTotals(3, 20, null);
        newPlan = CurriculumPlan.draftVersionOf(program, oldPlan.getVersionNumber() + 1, "Plan 2024",
                LocalDate.of(2027, 3, 1), 3, 20, null);
        entityManager.persist(newPlan);
        anatomy = subject("Anatomía", SubjectStatus.ACTIVE);
        math = subject("Matemática", SubjectStatus.ACTIVE);
        biology = subject("Biología", SubjectStatus.PENDING_APPROVAL);
        entry(oldPlan, anatomy, 10);
        entry(oldPlan, math, 10);
        entry(newPlan, math, 10);
        entry(newPlan, biology, 10);
        enrollment = enrollmentWithEquivalenceOf(program, anatomy);
        entityManager.flush();
    }

    private Subject subject(String name, SubjectStatus status) {
        Subject subject = new Subject();
        subject.setCode(TestSubjectCodes.next());
        subject.setName(name + " " + UUID.randomUUID());
        subject.setStatus(status);
        entityManager.persist(subject);
        return subject;
    }

    private void entry(CurriculumPlan plan, Subject subject, int credits) {
        ProgramSubject entry = new ProgramSubject();
        entry.setProgram(plan.getProgram());
        entry.setPlan(plan);
        entry.setSubject(subject);
        entry.setCredits(credits);
        entry.setCurricularYear(1);
        entry.setStatus(StatusType.ACTIVE);
        entityManager.persist(entry);
    }

    private ProgramEnrollment enrollmentWithEquivalenceOf(Program program, Subject subject) {
        Person person = person("ALUMNO");
        Student student = new Student();
        Institution institution = new Institution();
        institution.setName("Instituto " + UUID.randomUUID());
        entityManager.persist(institution);
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(program);
        programEnrollment.setPlan(oldPlan);
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.of(2025, 3, 1, 10, 0));
        entityManager.persist(programEnrollment);
        SubjectEquivalence equivalence = new SubjectEquivalence();
        equivalence.setProgramEnrollment(programEnrollment);
        equivalence.setSubjectId(subject.getId());
        equivalence.setOriginInstitution("Otra institución");
        equivalence.setOriginSubjectName("Anatomía I");
        equivalence.setOriginScore(Grade.of(new BigDecimal("8")));
        equivalence.setRecognizedOn(LocalDate.of(2025, 5, 20));
        equivalence.setResolutionNumber("R-1");
        equivalence.setReason("Equivalencia de prueba");
        equivalence.setRecordedById(person.getId());
        equivalence.setRecordedAt(LocalDateTime.of(2025, 5, 20, 10, 0));
        entityManager.persist(equivalence);
        return programEnrollment;
    }

    private Person person(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("mapping-" + roleName.toLowerCase() + "-" + UUID.randomUUID());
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

    private long draftMapping() throws Exception {
        String response = mockMvc.perform(post("/curriculum-plans/{id}/mappings", newPlan.getId())
                        .header("Authorization", staffToken).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private String confirmedRows() {
        return "{\"items\":["
                + "{\"fromSubjectId\":" + math.getId() + ",\"toSubjectId\":" + math.getId()
                + ",\"kind\":\"SAME\",\"proposed\":false,\"carryRegularity\":true},"
                + "{\"fromSubjectId\":" + anatomy.getId() + ",\"toSubjectId\":" + biology.getId()
                + ",\"kind\":\"REPLACED\",\"proposed\":false,\"approvalTransfer\":true,\"carryRegularity\":false,"
                + "\"notes\":\"Biología reemplaza a Anatomía\"}]}";
    }

    private void confirmAndPublish(long mappingId) throws Exception {
        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(confirmedRows()))
                .andExpect(status().isOk());
        submitAndPublish(mappingId);
    }

    private void submitAndPublish(long mappingId) throws Exception {
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", staffToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId).header("Authorization", directorToken))
                .andExpect(status().isOk());
    }

    @Test
    void theAssistedDraftProposesRowsAndBlocksPublicationWhileAnApprovedSubjectIsUnconfirmed() throws Exception {
        long mappingId = draftMapping();

        mockMvc.perform(get("/curriculum-plan-mappings/{id}", mappingId).header("Authorization", staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.items[?(@.kind == 'SAME')].proposed").value(false))
                .andExpect(jsonPath("$.items[?(@.kind == 'REMOVED')].approvedStudentCount").value(1))
                .andExpect(jsonPath("$.items[?(@.kind == 'ADDED')].proposed").value(true))
                .andExpect(jsonPath("$.validation.publishable").value(false))
                .andExpect(jsonPath("$.validation.errors[0].code").value("APPROVED_SUBJECT_UNCONFIRMED"));
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", staffToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_INVALID"));
    }

    @Test
    void publishingAConfirmedMappingChangesNoStudentPlanAndFreezesTheVersion() throws Exception {
        long mappingId = draftMapping();

        confirmAndPublish(mappingId);

        mockMvc.perform(get("/curriculum-plan-mappings/{id}", mappingId).header("Authorization", staffToken))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.validation").isEmpty())
                .andExpect(jsonPath("$.validationSnapshot").isNotEmpty());
        entityManager.clear();
        assertThat(entityManager.find(ProgramEnrollment.class, enrollment.getId()).getPlan().getId())
                .isEqualTo(oldPlan.getId());
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PLAN_MAPPING_PUBLISHED' "
                + "and entity_id = ?", Integer.class, mappingId)).isEqualTo(1);
        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(confirmedRows()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_NOT_EDITABLE"));
    }

    @Test
    void aNewVersionStartsFromThePublishedOneAndSupersedesItWhenPublished() throws Exception {
        long firstId = draftMapping();
        confirmAndPublish(firstId);

        long secondId = draftMapping();
        mockMvc.perform(get("/curriculum-plan-mappings/{id}", secondId).header("Authorization", staffToken))
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.items[?(@.kind == 'REPLACED')].notes").value("Biología reemplaza a Anatomía"))
                .andExpect(jsonPath("$.validation.publishable").value(true));
        submitAndPublish(secondId);

        mockMvc.perform(get("/curriculum-plans/{id}/mappings", newPlan.getId()).header("Authorization", staffToken))
                .andExpect(jsonPath("$[0].version").value(2))
                .andExpect(jsonPath("$[0].status").value("PUBLISHED"))
                .andExpect(jsonPath("$[1].status").value("SUPERSEDED"));
    }

    @Test
    void aSecondDraftForTheSamePlansIsRejected() throws Exception {
        draftMapping();

        mockMvc.perform(post("/curriculum-plans/{id}/mappings", newPlan.getId()).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fromPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_DRAFT_EXISTS"));
    }

    @Test
    void aMappingTowardsAnEarlierPlanIsRejected() throws Exception {
        mockMvc.perform(post("/curriculum-plans/{id}/mappings", oldPlan.getId()).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fromPlanId\":" + newPlan.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_PLANS_MISMATCH"));
    }

    @Test
    void aRowWhoseSubjectsDoNotMatchItsKindIsRejected() throws Exception {
        long mappingId = draftMapping();
        String sameWithTwoSubjects = "{\"items\":[{\"fromSubjectId\":" + anatomy.getId() + ",\"toSubjectId\":"
                + biology.getId() + ",\"kind\":\"SAME\",\"proposed\":false,\"carryRegularity\":true}]}";

        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(sameWithTwoSubjects))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PLAN_MAPPING_ROW"));
    }

    @Test
    void thePrecheckWarnsAboutSubjectsNotYetActiveAndBlocksOnlyOnMissingCredits() throws Exception {
        mockMvc.perform(get("/curriculum-plans/{id}/precheck", newPlan.getId()).header("Authorization", staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previousPlanId").value(oldPlan.getId()))
                .andExpect(jsonPath("$.blocked").value(false))
                .andExpect(jsonPath("$.warnings[0].code").value("SUBJECT_NOT_ACTIVE"))
                .andExpect(jsonPath("$.warnings[0].subjectId").value(biology.getId()));

        newPlan.changeTotals(null, 30, null);
        entityManager.flush();

        mockMvc.perform(get("/curriculum-plans/{id}/precheck", newPlan.getId()).header("Authorization", staffToken))
                .andExpect(jsonPath("$.blocked").value(true))
                .andExpect(jsonPath("$.missingCredits").value(10));
    }

    @Test
    void aTeacherOrPreceptorCannotSeeOrEditMappings() throws Exception {
        long mappingId = draftMapping();

        for (String role : new String[] {"DOCENTE", "PRECEPTOR"}) {
            String token = tokenWithRole(role);
            mockMvc.perform(get("/curriculum-plan-mappings/{id}", mappingId).header("Authorization", token))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId).header("Authorization", token))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void copyingAnOlderPlanDraftsTheMappingFromTheImmediatelyPreviousVersion() throws Exception {
        String body = "{\"name\":\"Plan 2025\",\"validFrom\":\"2028-03-01\",\"copyFromPlanId\":" + oldPlan.getId() + "}";
        String response = mockMvc.perform(post("/programs/{id}/curriculum-plans", oldPlan.getProgram().getId())
                        .header("Authorization", staffToken).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long copyId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/curriculum-plans/{id}/mappings", copyId).header("Authorization", staffToken))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fromPlanId").value(newPlan.getId()))
                .andExpect(jsonPath("$[0].status").value("DRAFT"));
    }

    @Test
    void theMappingExposesBothPlansAndTheStudentCounters() throws Exception {
        long mappingId = draftMapping();

        mockMvc.perform(get("/curriculum-plan-mappings/{id}", mappingId).header("Authorization", staffToken))
                .andExpect(jsonPath("$.fromPlan.id").value(oldPlan.getId()))
                .andExpect(jsonPath("$.fromPlan.versionNumber").value(oldPlan.getVersionNumber()))
                .andExpect(jsonPath("$.toPlan.name").value("Plan 2024"))
                .andExpect(jsonPath("$.toPlan.resolutionNumber").isEmpty())
                .andExpect(jsonPath("$.outdated").value(false))
                .andExpect(jsonPath("$.items[?(@.kind == 'REMOVED')].regularStudentCount").value(0))
                .andExpect(jsonPath("$.items[?(@.kind == 'SAME')].changes[*]").isEmpty());
    }

    @Test
    void aSameRowListsWhatChangedBetweenThePlans() throws Exception {
        newPlanEntryOf(math).setCurricularYear(2);
        entityManager.flush();
        long mappingId = draftMapping();

        mockMvc.perform(get("/curriculum-plan-mappings/{id}", mappingId).header("Authorization", staffToken))
                .andExpect(jsonPath("$.items[?(@.kind == 'SAME')].changes[0].field").value("YEAR"))
                .andExpect(jsonPath("$.items[?(@.kind == 'SAME')].changes[0].before").value("1"))
                .andExpect(jsonPath("$.items[?(@.kind == 'SAME')].changes[0].after").value("2"));
    }

    private ProgramSubject newPlanEntryOf(Subject subject) {
        return entityManager.createQuery("select ps from ProgramSubject ps where ps.plan.id = :planId and ps.subject.id = :subjectId",
                        ProgramSubject.class)
                .setParameter("planId", newPlan.getId()).setParameter("subjectId", subject.getId()).getSingleResult();
    }

    @Test
    void aPublishedMappingBecomesOutdatedWhenTheNewPlanGainsASubject() throws Exception {
        long mappingId = draftMapping();
        confirmAndPublish(mappingId);
        entry(newPlan, subject("Ética", SubjectStatus.ACTIVE), 10);
        entityManager.flush();

        mockMvc.perform(get("/curriculum-plan-mappings/{id}", mappingId).header("Authorization", staffToken))
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.outdated").value(true));
    }

    @Test
    void aMappingBetweenNonConsecutiveVersionsIsRejected() throws Exception {
        CurriculumPlan thirdPlan = CurriculumPlan.draftVersionOf(oldPlan.getProgram(), newPlan.getVersionNumber() + 1,
                "Plan 2026", LocalDate.of(2029, 3, 1), 3, 20, null);
        entityManager.persist(thirdPlan);
        entityManager.flush();

        mockMvc.perform(post("/curriculum-plans/{id}/mappings", thirdPlan.getId()).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fromPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_PLANS_MISMATCH"));
    }

    @Test
    void aRowWithASubjectOutsideThePlanIsRejectedWithABadRequest() throws Exception {
        long mappingId = draftMapping();
        Subject stranger = subject("Ajena", SubjectStatus.ACTIVE);
        entityManager.flush();
        String body = "{\"items\":[{\"fromSubjectId\":" + stranger.getId() + ",\"kind\":\"REMOVED\",\"proposed\":false}]}";

        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_SUBJECT_OUTSIDE_PLAN"));
    }

    @Test
    void rowsWithoutExplicitFlagsGetTheDefaultsOfTheirKind() throws Exception {
        long mappingId = draftMapping();
        String body = "{\"items\":["
                + "{\"fromSubjectId\":" + math.getId() + ",\"toSubjectId\":" + math.getId() + ",\"kind\":\"SAME\",\"proposed\":false},"
                + "{\"fromSubjectId\":" + anatomy.getId() + ",\"toSubjectId\":" + biology.getId()
                + ",\"kind\":\"REPLACED\",\"proposed\":false}]}";

        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.kind == 'SAME')].carryRegularity").value(true))
                .andExpect(jsonPath("$.items[?(@.kind == 'REPLACED')].carryRegularity").value(false))
                .andExpect(jsonPath("$.items[?(@.kind == 'REPLACED')].approvalTransfer").value(true));
    }

    @Test
    void mergingTwoSubjectsIntoOneNeedsTheSameRuleAndItIsReturned() throws Exception {
        long mappingId = draftMapping();
        String merged = "{\"items\":["
                + "{\"fromSubjectId\":" + math.getId() + ",\"toSubjectId\":" + math.getId() + ",\"kind\":\"SAME\",\"proposed\":false},"
                + "{\"fromSubjectId\":" + anatomy.getId() + ",\"toSubjectId\":" + math.getId()
                + ",\"kind\":\"EQUIVALENT\",\"proposed\":false},"
                + "{\"toSubjectId\":" + biology.getId() + ",\"kind\":\"ADDED\",\"proposed\":false}]}";

        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(merged))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validation.errors[?(@.code == 'MERGE_RULE_MISSING')]").value(hasSize(2)));

        String withRule = merged.replace("\"kind\":\"SAME\"", "\"kind\":\"SAME\",\"mergeRule\":\"ANY\"")
                .replace("\"kind\":\"EQUIVALENT\"", "\"kind\":\"EQUIVALENT\",\"mergeRule\":\"ANY\"");
        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(withRule))
                .andExpect(jsonPath("$.validation.publishable").value(true))
                .andExpect(jsonPath("$.items[?(@.kind == 'EQUIVALENT')].mergeRule").value("ANY"));
    }

    private void confirmRows(long mappingId) throws Exception {
        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(confirmedRows()))
                .andExpect(status().isOk());
    }

    private long submittedMapping() throws Exception {
        long mappingId = draftMapping();
        confirmRows(mappingId);
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", staffToken))
                .andExpect(status().isOk());
        return mappingId;
    }

    private int auditCount(String action, long mappingId) {
        return jdbcTemplate.queryForObject("select count(*) from audit_log where action = ? and entity_id = ?",
                Integer.class, action, mappingId);
    }

    private String statusOf(long mappingId) {
        return jdbcTemplate.queryForObject("select status from curriculum_plan_mapping where id = ?", String.class, mappingId);
    }

    @Test
    void submitByAdministrativeMovesDraftToSubmitted() throws Exception {
        long mappingId = draftMapping();
        confirmRows(mappingId);

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.submittedById").isNumber())
                .andExpect(jsonPath("$.submittedAt").isNotEmpty())
                .andExpect(jsonPath("$.returnedNotes").isEmpty())
                .andExpect(jsonPath("$.validation.publishable").value(true));
        assertThat(auditCount("PLAN_MAPPING_SUBMITTED", mappingId)).isEqualTo(1);
    }

    @Test
    void submitWithBlockingValidationErrorsIsRejected() throws Exception {
        long mappingId = draftMapping();

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", staffToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_INVALID"));

        assertThat(statusOf(mappingId)).isEqualTo("DRAFT");
        assertThat(auditCount("PLAN_MAPPING_SUBMITTED", mappingId)).isZero();
    }

    @Test
    void preceptorCannotSubmit() throws Exception {
        long mappingId = draftMapping();
        confirmRows(mappingId);

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId)
                        .header("Authorization", tokenWithRole("PRECEPTOR")))
                .andExpect(status().isForbidden());

        assertThat(statusOf(mappingId)).isEqualTo("DRAFT");
    }

    @Test
    void submittedMappingIsNotEditable() throws Exception {
        long mappingId = submittedMapping();

        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(confirmedRows()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_NOT_EDITABLE"));
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/refresh-proposals", mappingId).header("Authorization", staffToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_NOT_EDITABLE"));
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", staffToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_NOT_EDITABLE"));
    }

    @Test
    void submittedMappingStillBlocksASecondDraftForTheSamePlans() throws Exception {
        submittedMapping();

        mockMvc.perform(post("/curriculum-plans/{id}/mappings", newPlan.getId()).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"fromPlanId\":" + oldPlan.getId() + "}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CURRICULUM_PLAN_MAPPING_DRAFT_EXISTS"));
    }

    @Test
    void directorPublishesSubmittedMapping() throws Exception {
        long mappingId = submittedMapping();

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId).header("Authorization", directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.publishedById").isNumber())
                .andExpect(jsonPath("$.submittedById").isNumber());
        assertThat(auditCount("PLAN_MAPPING_PUBLISHED", mappingId)).isEqualTo(1);
    }

    @Test
    void publishFromDraftIsRejected() throws Exception {
        long mappingId = draftMapping();
        confirmRows(mappingId);

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId).header("Authorization", directorToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_MAPPING_NOT_SUBMITTED"));

        assertThat(statusOf(mappingId)).isEqualTo("DRAFT");
    }

    @Test
    void submitterCannotPublishOwnMapping() throws Exception {
        long mappingId = draftMapping();
        confirmRows(mappingId);
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", directorToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId).header("Authorization", directorToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PLAN_MAPPING_NOT_SEGREGATED"));

        assertThat(statusOf(mappingId)).isEqualTo("SUBMITTED");
    }

    @Test
    void subdirectorCannotPublish() throws Exception {
        long mappingId = submittedMapping();
        String subdirectorToken = tokenWithRole("SUBDIRECTOR");

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId).header("Authorization", subdirectorToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/return", mappingId).header("Authorization", subdirectorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"Revisar\"}"))
                .andExpect(status().isForbidden());

        assertThat(statusOf(mappingId)).isEqualTo("SUBMITTED");
    }

    @Test
    void administrativeCannotPublishNorReturn() throws Exception {
        long mappingId = submittedMapping();

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/publish", mappingId).header("Authorization", staffToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/return", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"Revisar\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void directorReturnsWithNotesAndMappingGoesBackToDraft() throws Exception {
        long mappingId = submittedMapping();

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/return", mappingId).header("Authorization", directorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"Falta justificar Anatomía\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.returnedNotes").value("Falta justificar Anatomía"))
                .andExpect(jsonPath("$.returnedById").isNumber())
                .andExpect(jsonPath("$.returnedAt").isNotEmpty())
                .andExpect(jsonPath("$.submittedById").isEmpty());
        assertThat(auditCount("PLAN_MAPPING_RETURNED", mappingId)).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject("select reason from audit_log where action = 'PLAN_MAPPING_RETURNED' "
                + "and entity_id = ?", String.class, mappingId)).isEqualTo("Falta justificar Anatomía");
        mockMvc.perform(put("/curriculum-plan-mappings/{id}/items", mappingId).header("Authorization", staffToken)
                        .contentType(MediaType.APPLICATION_JSON).content(confirmedRows()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.returnedNotes").value("Falta justificar Anatomía"));
        mockMvc.perform(post("/curriculum-plan-mappings/{id}/submit", mappingId).header("Authorization", staffToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.returnedNotes").isEmpty())
                .andExpect(jsonPath("$.returnedById").isEmpty());
    }

    @Test
    void returnWithoutNotesIsRejected() throws Exception {
        long mappingId = submittedMapping();

        for (String body : new String[] {"{}", "{\"notes\":\"\"}", "{\"notes\":\"   \"}",
                "{\"notes\":\"" + "x".repeat(1001) + "\"}"}) {
            mockMvc.perform(post("/curriculum-plan-mappings/{id}/return", mappingId)
                            .header("Authorization", directorToken).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }

        assertThat(statusOf(mappingId)).isEqualTo("SUBMITTED");
    }

    @Test
    void returnFromDraftIsRejected() throws Exception {
        long mappingId = draftMapping();

        mockMvc.perform(post("/curriculum-plan-mappings/{id}/return", mappingId).header("Authorization", directorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"Revisar\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PLAN_MAPPING_NOT_SUBMITTED"));
    }
}
