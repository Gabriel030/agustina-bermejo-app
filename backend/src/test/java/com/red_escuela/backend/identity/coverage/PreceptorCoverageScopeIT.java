package com.red_escuela.backend.identity.coverage;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.attendance.api.AttendanceRiskScope;
import com.red_escuela.backend.attendance.api.AttendanceRiskScopeResolver;
import com.red_escuela.backend.attendance.domain.AttendanceChangeRequestScope;
import com.red_escuela.backend.attendance.specialist.AttendanceChangeRequestScopeResolver;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.api.PreceptorScopeFinder;
import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorCoverage;
import com.red_escuela.backend.identity.entity.PreceptorCoverageTarget;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageRepository;
import com.red_escuela.backend.identity.repository.PreceptorCoverageTargetRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PreceptorCoverageScopeIT extends AbstractIntegrationTest {

    private static final LocalDate STARTS_ON = LocalDate.of(2027, 5, 10);
    private static final LocalDate ENDS_ON = LocalDate.of(2027, 5, 20);

    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PreceptorAssignmentRepository assignments;
    @Autowired private PreceptorCoverageRepository coverages;
    @Autowired private PreceptorCoverageTargetRepository coverageTargets;
    @Autowired private PreceptorScopeFinder finder;
    @Autowired private AttendanceChangeRequestScopeResolver changeRequestScopeResolver;
    @Autowired private AttendanceRiskScopeResolver riskScopeResolver;

    private PreceptorCoverageFixtures fixtures;
    private Person holder;
    private Person replacement;
    private SubjectSection subjectSection;
    private CourseSubjectSection courseSection;
    private ProgramCohort cohort;
    private SubjectSection ownSection;
    private PreceptorCoverage coverage;

    @BeforeEach
    void seed() {
        ApplicationTime.useClock(MutableClock.INSTANCE);
        MutableClock.INSTANCE.setDate(STARTS_ON);
        fixtures = new PreceptorCoverageFixtures(entityManager, roleRepository, assignments);
        holder = fixtures.person("PRECEPTOR");
        replacement = fixtures.person("PRECEPTOR");
        subjectSection = fixtures.subjectSection();
        courseSection = fixtures.courseSection();
        cohort = fixtures.cohort();
        ownSection = fixtures.subjectSection();
        fixtures.assignToSubjectSection(holder, subjectSection);
        fixtures.assignToCourseSection(holder, courseSection);
        fixtures.assignToCohort(holder, cohort);
        fixtures.assignToSubjectSection(replacement, ownSection);
        coverage = coverageOf(PreceptorCoverageStatus.ACTIVE);
    }

    @AfterEach
    void restoreClock() {
        MutableClock.INSTANCE.reset();
        SecurityContextHolder.clearContext();
    }

    @Test
    void theReplacementSeesTheHoldersTargetsOnlyFromTheStartDayThroughTheEndDay() {
        MutableClock.INSTANCE.setDate(STARTS_ON.minusDays(1));
        assertThat(finder.assignedSubjectSectionIds(replacement.getId())).containsExactly(ownSection.getId());

        MutableClock.INSTANCE.setDate(STARTS_ON);
        assertCoveredAndOwn();

        MutableClock.INSTANCE.setDate(STARTS_ON.plusDays(5));
        assertCoveredAndOwn();

        MutableClock.INSTANCE.setDate(ENDS_ON);
        assertCoveredAndOwn();

        MutableClock.INSTANCE.setDate(ENDS_ON.plusDays(1));
        assertThat(finder.assignedSubjectSectionIds(replacement.getId())).containsExactly(ownSection.getId());
        assertThat(finder.assignedCourseSectionIds(replacement.getId())).isEmpty();
        assertThat(finder.assignedProgramCohortIds(replacement.getId())).isEmpty();
    }

    @Test
    void theEndDayCountsUntilTheLastMomentOfTheDay() {
        MutableClock.INSTANCE.setDateTime(ENDS_ON.atTime(23, 59, 59));

        assertCoveredAndOwn();
    }

    @Test
    void theHolderKeepsTheirOwnScopeBeforeDuringAndAfterTheCoverage() {
        for (LocalDate day : new LocalDate[] {STARTS_ON.minusDays(1), STARTS_ON, ENDS_ON, ENDS_ON.plusDays(1)}) {
            MutableClock.INSTANCE.setDate(day);

            assertThat(finder.assignedSubjectSectionIds(holder.getId())).containsExactly(subjectSection.getId());
            assertThat(finder.assignedCourseSectionIds(holder.getId())).containsExactly(courseSection.getId());
            assertThat(finder.assignedProgramCohortIds(holder.getId())).containsExactly(cohort.getId());
        }
    }

    @Test
    void anEndedEarlyOrCancelledCoverageNoLongerAddsScope() {
        MutableClock.INSTANCE.setDate(STARTS_ON.plusDays(1));
        coverage.setStatus(PreceptorCoverageStatus.ENDED_EARLY);
        coverage.setClosedBy(holder.getId());
        coverage.setClosedAt(ApplicationTime.now());
        coverages.saveAndFlush(coverage);
        assertThat(finder.assignedSubjectSectionIds(replacement.getId())).containsExactly(ownSection.getId());

        coverage.setStatus(PreceptorCoverageStatus.CANCELLED);
        coverages.saveAndFlush(coverage);
        assertThat(finder.assignedSubjectSectionIds(replacement.getId())).containsExactly(ownSection.getId());
    }

    @Test
    void aCoverageOnlyAddsScopeToItsOwnReplacement() {
        MutableClock.INSTANCE.setDate(STARTS_ON);
        Person bystander = fixtures.person("PRECEPTOR");

        assertThat(finder.assignedSubjectSectionIds(bystander.getId())).isEmpty();
        assertThat(finder.assignedProgramCohortIds(bystander.getId())).isEmpty();
    }

    @Test
    void attendanceChangeRequestQueueOfTheReplacementIncludesTheCoveredTargetsOnlyInsideTheWindow() {
        authenticateAsPreceptor(replacement);

        MutableClock.INSTANCE.setDate(STARTS_ON.minusDays(1));
        AttendanceChangeRequestScope before = changeRequestScopeResolver.currentScope();
        assertThat(before.unrestricted()).isFalse();
        assertThat(before.subjectSectionIds()).containsExactly(ownSection.getId());

        MutableClock.INSTANCE.setDate(STARTS_ON);
        AttendanceChangeRequestScope during = changeRequestScopeResolver.currentScope();
        assertThat(during.subjectSectionIds()).containsExactlyInAnyOrder(ownSection.getId(), subjectSection.getId());
        assertThat(during.courseSectionIds()).containsExactly(courseSection.getId());
        assertThat(during.programCohortIds()).containsExactly(cohort.getId());

        MutableClock.INSTANCE.setDate(ENDS_ON.plusDays(1));
        AttendanceChangeRequestScope after = changeRequestScopeResolver.currentScope();
        assertThat(after.subjectSectionIds()).containsExactly(ownSection.getId());
        assertThat(after.courseSectionIds()).isEmpty();
        assertThat(after.programCohortIds()).isEmpty();
    }

    @Test
    void attendanceChangeRequestQueueOfTheHolderIsUnchangedDuringTheCoverage() {
        authenticateAsPreceptor(holder);
        MutableClock.INSTANCE.setDate(STARTS_ON.plusDays(2));

        AttendanceChangeRequestScope scope = changeRequestScopeResolver.currentScope();

        assertThat(scope.subjectSectionIds()).containsExactly(subjectSection.getId());
        assertThat(scope.courseSectionIds()).containsExactly(courseSection.getId());
        assertThat(scope.programCohortIds()).containsExactly(cohort.getId());
    }

    @Test
    void attendanceRiskScopeOfTheReplacementIncludesTheCoveredSectionsAndCohortsOnlyInsideTheWindow() {
        authenticateAsPreceptor(replacement);

        MutableClock.INSTANCE.setDate(STARTS_ON);
        AttendanceRiskScope during = riskScopeResolver.scopeForCurrentUser(null, null, null);
        assertThat(during.unrestricted()).isFalse();
        assertThat(during.subjectSectionIds()).containsExactlyInAnyOrder(ownSection.getId(), subjectSection.getId());
        assertThat(during.programCohortIds()).containsExactly(cohort.getId());

        MutableClock.INSTANCE.setDate(ENDS_ON.plusDays(1));
        AttendanceRiskScope after = riskScopeResolver.scopeForCurrentUser(null, null, null);
        assertThat(after.subjectSectionIds()).containsExactly(ownSection.getId());
        assertThat(after.programCohortIds()).isEmpty();
    }

    private void assertCoveredAndOwn() {
        assertThat(finder.assignedSubjectSectionIds(replacement.getId())).containsExactlyInAnyOrder(ownSection.getId(), subjectSection.getId());
        assertThat(finder.assignedCourseSectionIds(replacement.getId())).containsExactly(courseSection.getId());
        assertThat(finder.assignedProgramCohortIds(replacement.getId())).containsExactly(cohort.getId());
    }

    private PreceptorCoverage coverageOf(PreceptorCoverageStatus status) {
        PreceptorCoverage saved = coverages.saveAndFlush(PreceptorCoverage.builder().holderPersonId(holder.getId())
                .replacementPersonId(replacement.getId()).startsOn(STARTS_ON).endsOn(ENDS_ON).status(status)
                .createdBy(fixtures.actor().getId()).build());
        coverageTargets.saveAndFlush(PreceptorCoverageTarget.builder().coverageId(saved.getId()).subjectSectionId(subjectSection.getId()).build());
        coverageTargets.saveAndFlush(PreceptorCoverageTarget.builder().coverageId(saved.getId()).courseSectionId(courseSection.getId()).build());
        coverageTargets.saveAndFlush(PreceptorCoverageTarget.builder().coverageId(saved.getId()).programCohortId(cohort.getId()).build());
        return saved;
    }

    private void authenticateAsPreceptor(Person person) {
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(person.getId().toString(), "n/a", "ROLE_PRECEPTOR"));
    }
}
