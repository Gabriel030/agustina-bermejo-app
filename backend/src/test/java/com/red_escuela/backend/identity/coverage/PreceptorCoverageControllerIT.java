package com.red_escuela.backend.identity.coverage;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PreceptorCoverageControllerIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JwtService jwtService;
    @Autowired private PreceptorAssignmentRepository assignments;
    @Autowired private PreceptorCoverageRepository coverages;
    @Autowired private JdbcTemplate jdbc;

    private PreceptorCoverageFixtures fixtures;
    private LocalDate today;
    private Person holder;
    private Person replacement;
    private Person director;
    private Person administrative;
    private SubjectSection subjectSection;
    private CourseSubjectSection courseSection;
    private ProgramCohort cohort;

    @BeforeEach
    void seed() {
        today = LocalDate.now();
        fixtures = new PreceptorCoverageFixtures(entityManager, roleRepository, assignments);
        holder = fixtures.person("PRECEPTOR");
        replacement = fixtures.person("PRECEPTOR");
        director = fixtures.person("DIRECTOR");
        administrative = fixtures.person("ADMINISTRATIVO");
        subjectSection = fixtures.subjectSection();
        courseSection = fixtures.courseSection();
        cohort = fixtures.cohort();
        fixtures.assignToSubjectSection(holder, subjectSection);
        fixtures.assignToCourseSection(holder, courseSection);
        fixtures.assignToCohort(holder, cohort);
    }

    @Test
    void directorCreatesACoverageWithoutTouchingAssignmentsAndItIsAudited() throws Exception {
        long assignmentsBefore = assignments.count();

        create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId(), courseSection.getId(), cohort.getId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.holderPersonId").value(holder.getId()))
                .andExpect(jsonPath("$.replacementPersonId").value(replacement.getId()))
                .andExpect(jsonPath("$.phase").value("CURRENT"))
                .andExpect(jsonPath("$.subjectSectionIds[0]").value(subjectSection.getId()))
                .andExpect(jsonPath("$.courseSectionIds[0]").value(courseSection.getId()))
                .andExpect(jsonPath("$.programCohortIds[0]").value(cohort.getId()))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        assertThat(assignments.count()).isEqualTo(assignmentsBefore);
        assertThat(assignments.findByPersonId(replacement.getId())).isEmpty();
        assertThat(auditCount("PRECEPTOR_COVERAGE_CREATED")).isEqualTo(1);
        String reason = jdbc.queryForObject("select reason from audit_log where action = 'PRECEPTOR_COVERAGE_CREATED' order by id desc limit 1", String.class);
        assertThat(reason).contains(subjectSection.getId().toString()).contains(courseSection.getId().toString()).contains(cohort.getId().toString());
    }

    @Test
    void administrativeCanCreateAFutureCoverageAndItIsUpcoming() throws Exception {
        create(administrative, holder, replacement, today.plusDays(3), today.plusDays(9), subjectSection.getId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phase").value("UPCOMING"));
    }

    @Test
    void aCoverageThatEndsTheSameDayItStartsIsAccepted() throws Exception {
        create(director, holder, replacement, today, today, subjectSection.getId()).andExpect(status().isCreated());
    }

    @Test
    void endBeforeStartIsRejectedByCode() throws Exception {
        create(director, holder, replacement, today.plusDays(2), today.plusDays(1), subjectSection.getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_DATES_INVALID"));
    }

    @Test
    void startInThePastIsRejectedByCodeButTodayIsAllowed() throws Exception {
        create(director, holder, replacement, today.minusDays(1), today.plusDays(2), subjectSection.getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_START_IN_PAST"));
        assertThat(coverages.count()).isZero();
    }

    @Test
    void datesAreRequired() throws Exception {
        mockMvc.perform(post("/preceptor-coverages").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"holderPersonId\":" + holder.getId() + ",\"replacementPersonId\":" + replacement.getId()
                                + ",\"subjectSectionIds\":[" + subjectSection.getId() + "]}")
                        .header("Authorization", bearer(director)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aCoverageWithoutTargetsIsRejectedByCode() throws Exception {
        create(director, holder, replacement, today, today.plusDays(2))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_TARGETS_REQUIRED"));
    }

    @Test
    void holderAndReplacementMustBeDifferentPeople() throws Exception {
        create(director, holder, holder, today, today.plusDays(2), subjectSection.getId())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_SAME_PERSON"));
    }

    @Test
    void anInactiveHolderIsRejectedBecauseWithdrawalsAreCoveredByReassignment() throws Exception {
        holder.setStatus(StatusType.INACTIVE);
        entityManager.flush();

        create(director, holder, replacement, today, today.plusDays(2), subjectSection.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_HOLDER_NOT_ACTIVE"));
        assertThat(coverages.count()).isZero();
    }

    @Test
    void aReplacementWithoutThePreceptorRoleIsRejectedByCode() throws Exception {
        create(director, holder, fixtures.person("DOCENTE"), today, today.plusDays(2), subjectSection.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_ROLE_REQUIRED"));
    }

    @Test
    void anInactiveReplacementIsRejectedByCode() throws Exception {
        create(director, holder, fixtures.inactivePreceptor(), today, today.plusDays(2), subjectSection.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_REPLACEMENT_NOT_ACTIVE"));
    }

    @Test
    void targetsTheHolderDoesNotHaveAreRejectedByCode() throws Exception {
        SubjectSection foreign = fixtures.subjectSection();

        create(director, holder, replacement, today, today.plusDays(2), subjectSection.getId(), foreign.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_TARGET_NOT_ASSIGNED_TO_HOLDER"));
        assertThat(coverages.count()).isZero();
    }

    @Test
    void aReplacementWhoAlreadyHasTheCommissionIsRejectedWithConflict() throws Exception {
        fixtures.assignToSubjectSection(replacement, subjectSection);

        create(director, holder, replacement, today, today.plusDays(2), subjectSection.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_REPLACEMENT_ALREADY_ASSIGNED"));
        assertThat(coverages.count()).isZero();
    }

    @Test
    void aReplacementWhoHasAnotherCommissionOfTheListIsStillRejected() throws Exception {
        fixtures.assignToCourseSection(replacement, courseSection);

        createWithTargets(director, holder, replacement, today, today.plusDays(2),
                "\"subjectSectionIds\":[" + subjectSection.getId() + "],\"courseSectionIds\":[" + courseSection.getId() + "]")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_REPLACEMENT_ALREADY_ASSIGNED"));
    }

    @Test
    void overlappingCoveragesOfTheSameHolderOverTheSameTargetAreRejected() throws Exception {
        create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId()).andExpect(status().isCreated());

        create(director, holder, fixtures.person("PRECEPTOR"), today.plusDays(10), today.plusDays(20), subjectSection.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_OVERLAP"));
        create(director, holder, replacement, today.plusDays(2), today.plusDays(3), subjectSection.getId())
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_OVERLAP"));
        assertThat(coverages.count()).isEqualTo(1);
    }

    @Test
    void coveragesOnDifferentTargetsOrConsecutiveDatesDoNotOverlap() throws Exception {
        create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId()).andExpect(status().isCreated());

        createWithTargets(director, holder, fixtures.person("PRECEPTOR"), today, today.plusDays(10), "\"courseSectionIds\":[" + courseSection.getId() + "]")
                .andExpect(status().isCreated());
        create(director, holder, fixtures.person("PRECEPTOR"), today.plusDays(11), today.plusDays(15), subjectSection.getId())
                .andExpect(status().isCreated());
        assertThat(coverages.count()).isEqualTo(3);
    }

    @Test
    void aCancelledCoverageNoLongerBlocksANewOneOverTheSameTarget() throws Exception {
        Long id = createdId(create(director, holder, replacement, today.plusDays(2), today.plusDays(10), subjectSection.getId()));
        mockMvc.perform(post("/preceptor-coverages/" + id + "/cancel").header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("CANCELLED"));

        create(director, holder, replacement, today.plusDays(2), today.plusDays(10), subjectSection.getId()).andExpect(status().isCreated());
    }

    @Test
    void currentCoverageCanBeEndedEarlyAndItIsAudited() throws Exception {
        Long id = createdId(create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId()));

        mockMvc.perform(post("/preceptor-coverages/" + id + "/end").header("Authorization", bearer(administrative)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("ENDED_EARLY"))
                .andExpect(jsonPath("$.closedAt").isNotEmpty());

        assertThat(auditCount("PRECEPTOR_COVERAGE_ENDED")).isEqualTo(1);
    }

    @Test
    void anUpcomingCoverageCannotBeEndedButCanBeCancelled() throws Exception {
        Long id = createdId(create(director, holder, replacement, today.plusDays(4), today.plusDays(10), subjectSection.getId()));

        mockMvc.perform(post("/preceptor-coverages/" + id + "/end").header("Authorization", bearer(director)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_NOT_ENDABLE"));
        mockMvc.perform(post("/preceptor-coverages/" + id + "/cancel").header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phase").value("CANCELLED"));

        assertThat(auditCount("PRECEPTOR_COVERAGE_CANCELLED")).isEqualTo(1);
    }

    @Test
    void aCurrentCoverageCannotBeCancelled() throws Exception {
        Long id = createdId(create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId()));

        mockMvc.perform(post("/preceptor-coverages/" + id + "/cancel").header("Authorization", bearer(director)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_NOT_CANCELLABLE"));
    }

    @Test
    void anExpiredOrAlreadyClosedCoverageCannotBeEndedAgain() throws Exception {
        PreceptorCoverage expired = persistExpiredCoverage();
        Long ended = createdId(create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId()));
        mockMvc.perform(post("/preceptor-coverages/" + ended + "/end").header("Authorization", bearer(director))).andExpect(status().isOk());

        mockMvc.perform(post("/preceptor-coverages/" + expired.getId() + "/end").header("Authorization", bearer(director)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_NOT_ENDABLE"));
        mockMvc.perform(post("/preceptor-coverages/" + ended + "/end").header("Authorization", bearer(director)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_NOT_ENDABLE"));
    }

    @Test
    void closingAnUnknownCoverageReturnsNotFound() throws Exception {
        mockMvc.perform(post("/preceptor-coverages/999999999/end").header("Authorization", bearer(director)))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/preceptor-coverages/999999999/cancel").header("Authorization", bearer(director)))
                .andExpect(status().isNotFound());
    }

    @Test
    void listingFiltersByPhase() throws Exception {
        create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId()).andExpect(status().isCreated());
        create(director, holder, fixtures.person("PRECEPTOR"), today.plusDays(20), today.plusDays(30), subjectSection.getId()).andExpect(status().isCreated());
        persistExpiredCoverage();

        mockMvc.perform(get("/preceptor-coverages").param("phase", "CURRENT").param("holderPersonId", holder.getId().toString())
                        .header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].phase").value("CURRENT"));
        mockMvc.perform(get("/preceptor-coverages").param("phase", "UPCOMING").param("holderPersonId", holder.getId().toString())
                        .header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].phase").value("UPCOMING"));
        mockMvc.perform(get("/preceptor-coverages").param("phase", "EXPIRED").param("holderPersonId", holder.getId().toString())
                        .header("Authorization", bearer(director)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].phase").value("EXPIRED"));
        mockMvc.perform(get("/preceptor-coverages").param("holderPersonId", holder.getId().toString())
                        .header("Authorization", bearer(administrative)))
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void everyOtherRoleIsForbiddenFromEveryOperationIncludingTheSubdirector() throws Exception {
        Long id = createdId(create(director, holder, replacement, today, today.plusDays(10), subjectSection.getId()));

        for (String role : new String[] {"DOCENTE", "ALUMNO", "PRECEPTOR", "SUBDIRECTOR"}) {
            Person actor = fixtures.person(role);
            mockMvc.perform(get("/preceptor-coverages").header("Authorization", bearer(actor))).andExpect(status().isForbidden());
            create(actor, holder, fixtures.person("PRECEPTOR"), today, today.plusDays(2), subjectSection.getId()).andExpect(status().isForbidden());
            mockMvc.perform(post("/preceptor-coverages/" + id + "/end").header("Authorization", bearer(actor))).andExpect(status().isForbidden());
            mockMvc.perform(post("/preceptor-coverages/" + id + "/cancel").header("Authorization", bearer(actor))).andExpect(status().isForbidden());
        }
        assertThat(coverages.count()).isEqualTo(1);
        assertThat(coverages.findById(id).orElseThrow().getStatus()).isEqualTo(PreceptorCoverageStatus.ACTIVE);
    }

    @Test
    void holderAssignmentsListEveryTargetOfTheHolderWithNamesByKind() throws Exception {
        mockMvc.perform(get("/preceptor-coverages/holder-assignments").param("holderPersonId", holder.getId().toString())
                        .header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectSections.length()").value(1))
                .andExpect(jsonPath("$.subjectSections[0].id").value(subjectSection.getId()))
                .andExpect(jsonPath("$.subjectSections[0].name").isNotEmpty())
                .andExpect(jsonPath("$.courseSections.length()").value(1))
                .andExpect(jsonPath("$.courseSections[0].id").value(courseSection.getId()))
                .andExpect(jsonPath("$.courseSections[0].name").isNotEmpty())
                .andExpect(jsonPath("$.programCohorts.length()").value(1))
                .andExpect(jsonPath("$.programCohorts[0].id").value(cohort.getId()))
                .andExpect(jsonPath("$.programCohorts[0].name").isNotEmpty());
    }

    @Test
    void holderAssignmentsOfAHolderWithoutAssignmentsAreEmptyLists() throws Exception {
        mockMvc.perform(get("/preceptor-coverages/holder-assignments").param("holderPersonId", replacement.getId().toString())
                        .header("Authorization", bearer(administrative)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectSections.length()").value(0))
                .andExpect(jsonPath("$.courseSections.length()").value(0))
                .andExpect(jsonPath("$.programCohorts.length()").value(0));
    }

    @Test
    void holderAssignmentsOfAnInactiveHolderAreRejectedWithHolderNotActive() throws Exception {
        holder.setStatus(StatusType.INACTIVE);
        entityManager.flush();

        mockMvc.perform(get("/preceptor-coverages/holder-assignments").param("holderPersonId", holder.getId().toString())
                        .header("Authorization", bearer(director)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PRECEPTOR_COVERAGE_HOLDER_NOT_ACTIVE"));
    }

    @Test
    void holderAssignmentsOfAnUnknownPersonAreEmptyLists() throws Exception {
        mockMvc.perform(get("/preceptor-coverages/holder-assignments").param("holderPersonId", "999999999")
                        .header("Authorization", bearer(director)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectSections.length()").value(0))
                .andExpect(jsonPath("$.courseSections.length()").value(0))
                .andExpect(jsonPath("$.programCohorts.length()").value(0));
    }

    @Test
    void holderAssignmentsAreForbiddenForEveryOtherRoleIncludingTheSubdirector() throws Exception {
        for (String role : new String[] {"DOCENTE", "ALUMNO", "PRECEPTOR", "SUBDIRECTOR"}) {
            mockMvc.perform(get("/preceptor-coverages/holder-assignments").param("holderPersonId", holder.getId().toString())
                            .header("Authorization", bearer(fixtures.person(role))))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void coverageResponsesCarryTheNamesOfTheirTargetsNextToTheIds() throws Exception {
        create(director, holder, replacement, today, today.plusDays(5), subjectSection.getId(), courseSection.getId(), cohort.getId())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectSections[0].id").value(subjectSection.getId()))
                .andExpect(jsonPath("$.subjectSections[0].name").isNotEmpty())
                .andExpect(jsonPath("$.courseSections[0].id").value(courseSection.getId()))
                .andExpect(jsonPath("$.courseSections[0].name").isNotEmpty())
                .andExpect(jsonPath("$.programCohorts[0].id").value(cohort.getId()))
                .andExpect(jsonPath("$.programCohorts[0].name").isNotEmpty());
        mockMvc.perform(get("/preceptor-coverages").param("holderPersonId", holder.getId().toString())
                        .header("Authorization", bearer(director)))
                .andExpect(jsonPath("$[0].subjectSections[0].name").isNotEmpty())
                .andExpect(jsonPath("$[0].subjectSectionIds[0]").value(subjectSection.getId()));
    }

    private PreceptorCoverage persistExpiredCoverage() {
        return coverages.saveAndFlush(PreceptorCoverage.builder().holderPersonId(holder.getId())
                .replacementPersonId(fixtures.person("PRECEPTOR").getId()).startsOn(today.minusDays(10)).endsOn(today.minusDays(1))
                .status(PreceptorCoverageStatus.ACTIVE).createdBy(director.getId()).build());
    }

    private ResultActions create(Person actor, Person holderPerson, Person replacementPerson, LocalDate startsOn, LocalDate endsOn,
                                 Long... subjectSectionIds) throws Exception {
        String ids = java.util.Arrays.stream(subjectSectionIds).filter(java.util.Objects::nonNull).map(String::valueOf)
                .collect(java.util.stream.Collectors.joining(","));
        return createWithTargets(actor, holderPerson, replacementPerson, startsOn, endsOn,
                ids.isEmpty() ? "\"subjectSectionIds\":[]" : "\"subjectSectionIds\":[" + ids + "]");
    }

    private ResultActions create(Person actor, Person holderPerson, Person replacementPerson, LocalDate startsOn, LocalDate endsOn,
                                 Long subjectSectionId, Long courseSectionId, Long cohortId) throws Exception {
        return createWithTargets(actor, holderPerson, replacementPerson, startsOn, endsOn, "\"subjectSectionIds\":[" + subjectSectionId
                + "],\"courseSectionIds\":[" + courseSectionId + "],\"programCohortIds\":[" + cohortId + "]");
    }

    private ResultActions createWithTargets(Person actor, Person holderPerson, Person replacementPerson, LocalDate startsOn,
                                            LocalDate endsOn, String targets) throws Exception {
        String body = "{\"holderPersonId\":" + holderPerson.getId() + ",\"replacementPersonId\":" + replacementPerson.getId()
                + ",\"startsOn\":\"" + startsOn + "\",\"endsOn\":\"" + endsOn + "\"," + targets + "}";
        return mockMvc.perform(post("/preceptor-coverages").contentType(MediaType.APPLICATION_JSON).content(body)
                .header("Authorization", bearer(actor)));
    }

    private Long createdId(ResultActions result) throws Exception {
        result.andExpect(status().isCreated());
        String body = result.andReturn().getResponse().getContentAsString();
        return Long.valueOf(com.jayway.jsonpath.JsonPath.read(body, "$.id").toString());
    }

    private String bearer(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private long auditCount(String action) {
        return jdbc.queryForObject("select count(*) from audit_log where action = ? and entity_type = 'PRECEPTOR_COVERAGE'", Long.class, action);
    }
}
