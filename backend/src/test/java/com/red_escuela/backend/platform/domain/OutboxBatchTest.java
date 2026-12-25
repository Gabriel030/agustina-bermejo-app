package com.red_escuela.backend.platform.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxBatchTest {

    private static OutboundMessage messageWithPayloadOf(int payloadChars) {
        return new OutboundMessage(UUID.randomUUID(), "FEEDBACK", 1, LocalDateTime.parse("2026-12-21T10:00:00"), "x".repeat(payloadChars));
    }

    private static List<OutboundMessage> smallMessages(int count) {
        return IntStream.range(0, count).mapToObj(index -> messageWithPayloadOf(10)).toList();
    }

    @Test
    void emptyCandidatesGiveAnEmptyBatch() {
        assertThat(OutboxBatch.takingFrom(List.of()).isEmpty()).isTrue();
    }

    @Test
    void batchHoldsAtMostTwentyMessages() {
        OutboxBatch batch = OutboxBatch.takingFrom(smallMessages(21));

        assertThat(batch.messages()).hasSize(20);
    }

    @Test
    void exactlyTwentyMessagesFitInOneBatch() {
        assertThat(OutboxBatch.takingFrom(smallMessages(20)).messages()).hasSize(20);
    }

    @Test
    void batchStopsBeforeExceedingFiveHundredTwelveKilobytes() {
        int payloadChars = 100 * 1024;
        List<OutboundMessage> candidates = List.of(messageWithPayloadOf(payloadChars), messageWithPayloadOf(payloadChars), messageWithPayloadOf(payloadChars),
                messageWithPayloadOf(payloadChars), messageWithPayloadOf(payloadChars), messageWithPayloadOf(payloadChars));

        OutboxBatch batch = OutboxBatch.takingFrom(candidates);

        assertThat(batch.messages()).hasSize(5);
    }

    @Test
    void aSingleMessageOverTheLimitStillTravelsAlone() {
        OutboxBatch batch = OutboxBatch.takingFrom(List.of(messageWithPayloadOf(600 * 1024), messageWithPayloadOf(10)));

        assertThat(batch.messages()).hasSize(1);
    }

    @Test
    void batchKeepsTheOrderOfTheCandidates() {
        List<OutboundMessage> candidates = smallMessages(3);

        assertThat(OutboxBatch.takingFrom(candidates).messages()).containsExactlyElementsOf(candidates);
    }
}
