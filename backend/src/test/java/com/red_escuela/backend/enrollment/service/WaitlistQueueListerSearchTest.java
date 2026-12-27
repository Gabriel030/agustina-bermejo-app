package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.WaitlistKind;
import com.red_escuela.backend.enrollment.dto.WaitlistQueueSummaryResponse;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WaitlistQueueListerSearchTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC);

    private final WaitlistQueue queue = queueWithThreeSections();
    private final WaitlistQueueLister lister = new WaitlistQueueLister(new WaitlistQueues(List.of(queue)), CLOCK);

    private static WaitlistQueue queueWithThreeSections() {
        WaitlistQueue queue = mock(WaitlistQueue.class);
        when(queue.kind()).thenReturn(WaitlistKind.PROGRAM_SECTION);
        when(queue.findQueues(null, null)).thenReturn(List.of(
                new WaitlistQueueSnapshot(1L, "Algebra A", "2026", 10, 10, 3, null),
                new WaitlistQueueSnapshot(2L, "Fisica B", "2026", 10, 10, 2, null),
                new WaitlistQueueSnapshot(3L, "Quimica C", "2026", 10, 10, 1, null)));
        when(queue.findQueueIdsWithWaitingPerson("perez")).thenReturn(Set.of(2L));
        when(queue.findQueueIdsWithWaitingPerson("algebra")).thenReturn(Set.of());
        return queue;
    }

    private List<String> namesFor(String text) {
        return lister.list(null, null, null, false, text, 0, 100).items().stream()
                .map(WaitlistQueueSummaryResponse::name)
                .toList();
    }

    @Test
    void withoutTextEveryQueueIsListed() {
        assertThat(namesFor(null)).hasSize(3);
    }

    @Test
    void blankTextListsEveryQueue() {
        assertThat(namesFor("   ")).hasSize(3);
    }

    @Test
    void textMatchingAQueueNameKeepsThatQueueIgnoringCase() {
        assertThat(namesFor("ALGEBRA")).containsExactly("Algebra A");
    }

    @Test
    void textMatchingAWaitingPersonKeepsTheQueueWhereThePersonWaits() {
        assertThat(namesFor("perez")).containsExactly("Fisica B");
    }

    @Test
    void textMatchingNothingListsNothing() {
        assertThat(namesFor("zzz")).isEmpty();
    }
}
