package com.red_escuela.backend.academicstructure.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class LoadedGradesProfileTest {

    private final EvaluationSchemeShape twoExamsOneCoursework = new EvaluationSchemeShape(2, 1, false);

    @Test
    void noLoadedGradesIsAdmittedByAnyScheme() {
        assertThat(LoadedGradesProfile.none().admittedBy(twoExamsOneCoursework)).isTrue();
        assertThat(LoadedGradesProfile.none().hasLoadedGrades()).isFalse();
    }

    @Test
    void examNumberEqualToExpectedCountIsAdmitted() {
        assertThat(new LoadedGradesProfile(2, 0, false).admittedBy(twoExamsOneCoursework)).isTrue();
    }

    @Test
    void examNumberAboveExpectedCountIsNotAdmitted() {
        assertThat(new LoadedGradesProfile(3, 0, false).admittedBy(twoExamsOneCoursework)).isFalse();
    }

    @Test
    void courseworkNumberAboveExpectedCountIsNotAdmitted() {
        assertThat(new LoadedGradesProfile(0, 2, false).admittedBy(twoExamsOneCoursework)).isFalse();
    }

    @Test
    void courseworkNumberEqualToExpectedCountIsAdmitted() {
        assertThat(new LoadedGradesProfile(0, 1, false).admittedBy(twoExamsOneCoursework)).isTrue();
    }

    @Test
    void finalGradeIsNotAdmittedBySchemeWithoutFinal() {
        assertThat(new LoadedGradesProfile(0, 0, true).admittedBy(twoExamsOneCoursework)).isFalse();
    }

    @Test
    void finalGradeIsAdmittedBySchemeWithFinal() {
        assertThat(new LoadedGradesProfile(0, 0, true).admittedBy(new EvaluationSchemeShape(2, 1, true))).isTrue();
    }

    @Test
    void anyLoadedComponentCountsAsLoadedGrades() {
        assertThat(new LoadedGradesProfile(0, 0, true).hasLoadedGrades()).isTrue();
        assertThat(new LoadedGradesProfile(0, 1, false).hasLoadedGrades()).isTrue();
        assertThat(new LoadedGradesProfile(1, 0, false).hasLoadedGrades()).isTrue();
    }
}
