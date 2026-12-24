package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.exception.StudentAgeRangeInvalidException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StudentSearchFiltersTest {

    private StudentSearchFilters withAges(Integer ageFrom, Integer ageTo) {
        return new StudentSearchFilters(null, null, null, null, false, false, null, null, null, ageFrom, ageTo, null);
    }

    @Test
    void equalBoundsAreAValidRange() {
        assertThat(withAges(18, 18).ageFrom()).isEqualTo(18);
    }

    @Test
    void openEndedRangesAreValid() {
        assertThat(withAges(null, 30).ageTo()).isEqualTo(30);
        assertThat(withAges(0, null).ageFrom()).isZero();
    }

    @Test
    void ageFromGreaterThanAgeToIsRejected() {
        assertThatThrownBy(() -> withAges(19, 18)).isInstanceOf(StudentAgeRangeInvalidException.class);
    }

    @Test
    void negativeAgesAreRejected() {
        assertThatThrownBy(() -> withAges(-1, null)).isInstanceOf(StudentAgeRangeInvalidException.class);
        assertThatThrownBy(() -> withAges(null, -1)).isInstanceOf(StudentAgeRangeInvalidException.class);
    }
}
