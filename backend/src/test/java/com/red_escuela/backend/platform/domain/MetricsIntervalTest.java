package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.exception.InvalidMetricsRangeException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MetricsIntervalTest {

    private static final LocalDateTime FROM = LocalDateTime.of(2026, 12, 20, 10, 0);

    @Test
    void givenAnHourAndAMinuteStep_whenBucketed_thenThereAreSixtyBuckets() {
        MetricsInterval interval = MetricsInterval.of(FROM, FROM.plusHours(1), 60);

        assertThat(interval.buckets()).hasSize(60);
        assertThat(interval.buckets().get(0)).isEqualTo(FROM);
        assertThat(interval.buckets().get(59)).isEqualTo(FROM.plusMinutes(59));
    }

    @Test
    void givenARangeNotDivisibleByTheStep_whenBucketed_thenTheLastBucketIsPartial() {
        MetricsInterval interval = MetricsInterval.of(FROM, FROM.plusMinutes(150), 3600);

        assertThat(interval.buckets()).containsExactly(FROM, FROM.plusHours(1), FROM.plusHours(2));
    }

    @Test
    void givenATimeInsideTheRange_whenLocatingItsBucket_thenItsBucketStartIsReturned() {
        MetricsInterval interval = MetricsInterval.of(FROM, FROM.plusHours(1), 300);

        assertThat(interval.bucketStartOf(FROM.plusMinutes(7))).contains(FROM.plusMinutes(5));
    }

    @Test
    void givenATimeOutsideTheRange_whenLocatingItsBucket_thenNothingIsReturned() {
        MetricsInterval interval = MetricsInterval.of(FROM, FROM.plusHours(1), 300);

        assertThat(interval.bucketStartOf(FROM.minusSeconds(1))).isEmpty();
        assertThat(interval.bucketStartOf(FROM.plusHours(1))).isEmpty();
    }

    @Test
    void givenMoreThanThreeHundredPoints_whenCreated_thenItIsRejected() {
        assertThatThrownBy(() -> MetricsInterval.of(FROM, FROM.plusHours(6), 60))
                .isInstanceOf(InvalidMetricsRangeException.class);
    }

    @Test
    void givenExactlyThreeHundredPoints_whenCreated_thenItIsAccepted() {
        assertThat(MetricsInterval.of(FROM, FROM.plusMinutes(300), 60).buckets()).hasSize(300);
    }

    @Test
    void givenAFromNotBeforeTo_whenCreated_thenItIsRejected() {
        assertThatThrownBy(() -> MetricsInterval.of(FROM, FROM, 60)).isInstanceOf(InvalidMetricsRangeException.class);
        assertThatThrownBy(() -> MetricsInterval.of(FROM, FROM.minusHours(1), 60)).isInstanceOf(InvalidMetricsRangeException.class);
    }

    @Test
    void givenAStepBelowOneSecond_whenCreated_thenItIsRejected() {
        assertThatThrownBy(() -> MetricsInterval.of(FROM, FROM.plusHours(1), 0)).isInstanceOf(InvalidMetricsRangeException.class);
    }

    @Test
    void givenNoStep_whenCreated_thenTheSmallestWholeMinuteStepFittingThreeHundredPointsIsChosen() {
        MetricsInterval day = MetricsInterval.withDefaultStep(FROM, FROM.plusDays(1));
        MetricsInterval month = MetricsInterval.withDefaultStep(FROM, FROM.plusDays(30));

        assertThat(day.stepSeconds()).isEqualTo(300);
        assertThat(month.stepSeconds()).isEqualTo(8640);
        assertThat(month.buckets()).hasSize(300);
    }
}
