package com.red_escuela.backend.academicstructure.domain.planmapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

class CurriculumPlanPrecheckTest {

    private static PlanSubjectEntry entry(long subjectId, String name, SubjectStatus status, int credits, int year) {
        return new PlanSubjectEntry(subjectId, name, status, credits, year, CurricularTerm.FIRST, null,
                ProgramSubjectCategory.MANDATORY, List.of());
    }

    @Test
    void aCompletePlanWithActiveSubjectsHasNoWarningsAndIsNotBlocked() {
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 100, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, entries, PlanCredits.of(3, 100, entries));

        assertThat(precheck.warnings()).isEmpty();
        assertThat(precheck.blocked()).isFalse();
    }

    @Test
    void subjectsNotActiveAndRepeatedWithOtherDataOnlyWarn() {
        List<PlanSubjectEntry> previous = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 10, 1));
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 12, 2),
                entry(2L, "Bioética", SubjectStatus.PENDING_APPROVAL, 8, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, previous, PlanCredits.of(3, 20, entries));

        assertThat(precheck.warnings()).extracting(PrecheckWarning::code, PrecheckWarning::subjectId)
                .containsExactly(
                        tuple(PrecheckWarningCode.SUBJECT_NOT_ACTIVE, 2L),
                        tuple(PrecheckWarningCode.SUBJECT_PLACEMENT_CHANGED, 1L));
        assertThat(precheck.blocked()).isFalse();
    }

    @Test
    void onlyMissingCreditsBlockThePlan() {
        List<PlanSubjectEntry> entries = List.of(entry(1L, "Anatomía", SubjectStatus.ACTIVE, 180, 1));

        CurriculumPlanPrecheck precheck = CurriculumPlanPrecheck.of(entries, List.of(), PlanCredits.of(3, 200, entries));

        assertThat(precheck.blocked()).isTrue();
        assertThat(precheck.credits().missingCredits()).isEqualTo(20);
    }
}
