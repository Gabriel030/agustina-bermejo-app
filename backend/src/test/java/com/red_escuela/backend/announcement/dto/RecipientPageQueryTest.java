package com.red_escuela.backend.announcement.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RecipientPageQueryTest {

    @Test
    void missingParametersFallBackToTheFirstPageOfTheDefaultSizeWithoutPaging() {
        RecipientPageQuery query = RecipientPageQuery.of(null, null, null);

        assertThat(query.toPageable().isUnpaged()).isTrue();
        assertThat(RecipientPageQuery.of(null, 0, null).toPageable().isUnpaged()).isFalse();
        assertThat(RecipientPageQuery.of(null, null, 5).toPageable().isUnpaged()).isFalse();

        assertThat(query.page()).isZero();
        assertThat(query.size()).isEqualTo(RecipientPageQuery.DEFAULT_SIZE);
        assertThat(query.search()).isNull();
        assertThat(query.likePattern()).isEqualTo("%");
    }

    @Test
    void negativePageAndOversizedOrZeroSizeAreClamped() {
        assertThat(RecipientPageQuery.of(null, -3, 100_000).page()).isZero();
        assertThat(RecipientPageQuery.of(null, -3, 100_000).size()).isEqualTo(RecipientPageQuery.MAX_SIZE);
        assertThat(RecipientPageQuery.of(null, 0, 0).size()).isEqualTo(1);
    }

    @Test
    void blankSearchIsTreatedAsNoSearch() {
        assertThat(RecipientPageQuery.of("   ", 0, 10).search()).isNull();
    }

    @Test
    void likePatternIsLowercasedTrimmedAndEscapesWildcards() {
        assertThat(RecipientPageQuery.of(" Ana_%\\ ", 0, 10).likePattern()).isEqualTo("%ana\\_\\%\\\\%");
    }
}
