package com.red_escuela.backend.reports.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudentConditionTest {

    @Test
    void activeStudentWithoutFreeSectionIsRegular() {
        assertThat(StudentCondition.of(false, false)).isEqualTo(StudentCondition.REGULAR);
    }

    @Test
    void pausedStudentIsNotRegular() {
        assertThat(StudentCondition.of(true, false)).isEqualTo(StudentCondition.NOT_REGULAR);
    }

    @Test
    void activeStudentWithAFreeSectionIsNotRegular() {
        assertThat(StudentCondition.of(false, true)).isEqualTo(StudentCondition.NOT_REGULAR);
    }

    @Test
    void conditionFilterDefaultsToRegularWhenAbsent() {
        assertThat(StudentConditionFilter.parse(null)).isEqualTo(StudentConditionFilter.REGULAR);
        assertThat(StudentConditionFilter.parse(" ")).isEqualTo(StudentConditionFilter.REGULAR);
    }

    @Test
    void conditionFilterParsesCaseInsensitively() {
        assertThat(StudentConditionFilter.parse("not_regular")).isEqualTo(StudentConditionFilter.NOT_REGULAR);
        assertThat(StudentConditionFilter.parse("All")).isEqualTo(StudentConditionFilter.ALL);
    }

    @Test
    void conditionFilterRejectsUnknownValues() {
        assertThatThrownBy(() -> StudentConditionFilter.parse("FREE")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void conditionFilterAcceptsOnlyMatchingConditions() {
        assertThat(StudentConditionFilter.REGULAR.accepts(StudentCondition.REGULAR)).isTrue();
        assertThat(StudentConditionFilter.REGULAR.accepts(StudentCondition.NOT_REGULAR)).isFalse();
        assertThat(StudentConditionFilter.NOT_REGULAR.accepts(StudentCondition.REGULAR)).isFalse();
        assertThat(StudentConditionFilter.NOT_REGULAR.accepts(StudentCondition.NOT_REGULAR)).isTrue();
        assertThat(StudentConditionFilter.ALL.accepts(StudentCondition.REGULAR)).isTrue();
        assertThat(StudentConditionFilter.ALL.accepts(StudentCondition.NOT_REGULAR)).isTrue();
    }
}
