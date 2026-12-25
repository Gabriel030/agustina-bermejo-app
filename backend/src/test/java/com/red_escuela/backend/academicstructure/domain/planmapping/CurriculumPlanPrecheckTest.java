package com.red_escuela.backend.academicstructure.domain.planmapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.SubjectPeriodType;
import com.red_escuela.backend.academicstructure.entity.SubjectRecurrence;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class CurriculumPlanPrecheckTest {

    private static PlanSubjectEntry entry(long subjectId, String name, SubjectStatus status, int credits, int year) {
        return new PlanSubjectEntry(subjectId, name, status, credits, year, CurricularTerm.FIRST, null,
                ProgramSubjectCategory.MANDATORY, List.of(), List.of(), null);
    }

    private static PlanSubjectEntry activeEntry(long subjectId, String name, int credits, int year, CurricularTerm term,
                                                SubjectRecurrence recurrence, ProgramSubjectCategory category) {
        return new PlanSubjectEntry(subjectId, name, SubjectStatus.ACTIVE, credits, year, term, recurrence, category,
                List.of(), List.of(), null);
    }

    private static PlanSubjectEntry withCorequisites(long subjectId, String name, Long... corequisiteIds) {
        return new PlanSubjectEntry(subjectId, name, SubjectStatus.ACTIVE, 10, 1, CurricularTerm.FIRST, null,
                ProgramSubjectCategory.MANDATORY, List.of(), List.of(corequisiteIds), null);
    }

    private static CurriculumPlanPrecheck precheck(List<PlanSubjectEntry> entries, List<PlanSubjectEntry> previous) {
        return CurriculumPlanPrecheck.of(entries, previous, PlanCredits.of(3, 1, entries));
    }

    @Test
    void aCompletePlanWithActiveSubjectsHasNoWarningsAndIsNotBlocked() {
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 100, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, entries, PlanCredits.of(3, 100, entries));

        assertThat(precheck.warnings()).isEmpty();
        assertThat(precheck.blocked()).isFalse();
    }

    @Test
    void planWithoutCreditsIsNotBlockedEvenWithoutRequiredCredits() {
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 0, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, entries, PlanCredits.of(3, null, false, entries));

        assertThat(precheck.blocked()).isFalse();
        assertThat(precheck.credits().missingCredits()).isZero();
    }

    @Test
    void planWithCreditsIsBlockedWhenSubjectsDoNotReachTheRequiredCredits() {
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 0, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, entries, PlanCredits.of(3, 10, true, entries));

        assertThat(precheck.blocked()).isTrue();
    }

    @Test
    void inactiveSubjectsOnlyWarn() {
        List<PlanSubjectEntry> entries = List.of(entry(2L, "Bioética", SubjectStatus.PENDING_APPROVAL, 8, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, List.of(), PlanCredits.of(3, 8, entries));

        assertThat(precheck.warnings()).extracting(PrecheckWarning::code, PrecheckWarning::subjectId)
                .containsExactly(tuple(PrecheckWarningCode.SUBJECT_NOT_ACTIVE, 2L));
        assertThat(precheck.blocked()).isFalse();
    }

    @Test
    void aChangeOfYearIsReportedWithTheValueBeforeAndAfter() {
        List<PlanSubjectEntry> previous = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 10, 1));
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 10, 2));

        CurriculumPlanPrecheck precheck = precheck(entries, previous);

        assertThat(precheck.warnings()).extracting(PrecheckWarning::code, PrecheckWarning::change)
                .containsExactly(tuple(PrecheckWarningCode.SUBJECT_YEAR_CHANGED,
                        new PlanSubjectChange(PlanSubjectField.YEAR, "1", "2")));
        assertThat(precheck.warnings().getFirst().message()).doesNotContain("nueva");
    }

    @Test
    void everyChangedFieldProducesItsOwnWarning() {
        List<PlanSubjectEntry> previous = List.of(activeEntry(1L, "Anatomía", 10, 1, CurricularTerm.FIRST,
                SubjectRecurrence.PROMOTIONAL, ProgramSubjectCategory.MANDATORY));
        List<PlanSubjectEntry> entries = List.of(activeEntry(1L, "Anatomía", 12, 2, CurricularTerm.ANNUAL,
                SubjectRecurrence.ANNUAL, ProgramSubjectCategory.ELECTIVE));

        CurriculumPlanPrecheck precheck = precheck(entries, previous);

        assertThat(precheck.warnings()).extracting(PrecheckWarning::code).containsExactly(
                PrecheckWarningCode.SUBJECT_YEAR_CHANGED, PrecheckWarningCode.SUBJECT_TERM_CHANGED,
                PrecheckWarningCode.SUBJECT_RECURRENCE_CHANGED, PrecheckWarningCode.SUBJECT_CREDITS_CHANGED,
                PrecheckWarningCode.SUBJECT_CATEGORY_CHANGED);
        assertThat(precheck.warnings().get(1).message()).contains("1.º cuatrimestre").contains("anual");
    }

    @Test
    void aSubjectThatKeepsItsPlacementHasNoFieldWarnings() {
        List<PlanSubjectEntry> entries = List.of(activeEntry(1L, "Anatomía", 10, 1, CurricularTerm.FIRST,
                SubjectRecurrence.PROMOTIONAL, ProgramSubjectCategory.MANDATORY));

        assertThat(precheck(entries, entries).warnings()).isEmpty();
    }

    @Test
    void anAddedAndARemovedCorequisiteAreReported() {
        List<PlanSubjectEntry> previous = List.of(withCorequisites(1L, "Anatomía", 2L), entry(2L, "Biología",
                SubjectStatus.ACTIVE, 10, 1), entry(3L, "Ética", SubjectStatus.ACTIVE, 10, 1));
        List<PlanSubjectEntry> entries = List.of(withCorequisites(1L, "Anatomía", 3L), entry(2L, "Biología",
                SubjectStatus.ACTIVE, 10, 1), entry(3L, "Ética", SubjectStatus.ACTIVE, 10, 1));

        CurriculumPlanPrecheck precheck = precheck(entries, previous);

        assertThat(precheck.warnings()).extracting(PrecheckWarning::code, PrecheckWarning::subjectId)
                .containsExactly(tuple(PrecheckWarningCode.COREQUISITE_ADDED, 1L),
                        tuple(PrecheckWarningCode.COREQUISITE_REMOVED, 1L));
        assertThat(precheck.warnings().getFirst().message()).contains("Ética");
        assertThat(precheck.warnings().getLast().message()).contains("Biología");
    }

    @Test
    void anAnnualSubjectInThePlanWhoseCatalogPeriodIsQuarterlyWarns() {
        PlanSubjectEntry annualInPlan = new PlanSubjectEntry(1L, "Anatomía", SubjectStatus.ACTIVE, 10, 1,
                CurricularTerm.ANNUAL, SubjectRecurrence.ANNUAL, ProgramSubjectCategory.MANDATORY, List.of(), List.of(),
                SubjectPeriodType.QUARTERLY);

        CurriculumPlanPrecheck precheck = precheck(List.of(annualInPlan), List.of());

        assertThat(precheck.warnings()).extracting(PrecheckWarning::code)
                .containsExactly(PrecheckWarningCode.SUBJECT_PERIOD_MISMATCH);
    }

    @Test
    void anAnnualSubjectInThePlanWhoseCatalogPeriodIsAnnualDoesNotWarn() {
        PlanSubjectEntry annualInPlan = new PlanSubjectEntry(1L, "Anatomía", SubjectStatus.ACTIVE, 10, 1,
                CurricularTerm.ANNUAL, SubjectRecurrence.ANNUAL, ProgramSubjectCategory.MANDATORY, List.of(), List.of(),
                SubjectPeriodType.ANNUAL);

        assertThat(precheck(List.of(annualInPlan), List.of()).warnings()).isEmpty();
    }

    @Test
    void onlyMissingCreditsBlockThePlan() {
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 180, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, List.of(), PlanCredits.of(3, 200, entries));

        assertThat(precheck.blocked()).isTrue();
        assertThat(precheck.credits().missingCredits()).isEqualTo(20);
    }
}
