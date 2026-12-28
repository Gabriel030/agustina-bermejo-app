package com.red_escuela.backend.feedback.domain;

import com.red_escuela.backend.feedback.exception.PlatformFeedbackRequestInvalidException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PlatformFeedbackSortTest {

    @Test
    void missingSortIsNewestFirst() {
        assertThat(PlatformFeedbackSort.parse(null)).isEqualTo(new PlatformFeedbackSort("submittedAt", false));
        assertThat(PlatformFeedbackSort.parse("  ")).isEqualTo(new PlatformFeedbackSort("submittedAt", false));
    }

    @Test
    void knownPropertyAndDirectionAreParsedIgnoringCase() {
        assertThat(PlatformFeedbackSort.parse("title,ASC")).isEqualTo(new PlatformFeedbackSort("title", true));
        assertThat(PlatformFeedbackSort.parse("status,desc")).isEqualTo(new PlatformFeedbackSort("status", false));
        assertThat(PlatformFeedbackSort.parse("receivedAt")).isEqualTo(new PlatformFeedbackSort("receivedAt", false));
    }

    @Test
    void unknownPropertyOrDirectionIsRejected() {
        assertThatThrownBy(() -> PlatformFeedbackSort.parse("reporterEmail,asc")).isInstanceOf(PlatformFeedbackRequestInvalidException.class);
        assertThatThrownBy(() -> PlatformFeedbackSort.parse("title,sideways")).isInstanceOf(PlatformFeedbackRequestInvalidException.class);
        assertThatThrownBy(() -> PlatformFeedbackSort.parse("title,asc,extra")).isInstanceOf(PlatformFeedbackRequestInvalidException.class);
    }
}
