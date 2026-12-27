package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.WaitlistKind;
import com.red_escuela.backend.enrollment.dto.WaitlistQueueSummaryResponse;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WaitlistQueueListerFreeSeatTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-11T12:00:00Z"), ZoneOffset.UTC);

    private final WaitlistQueue queue = queueOfKind();
    private final WaitlistQueueLister lister = new WaitlistQueueLister(new WaitlistQueues(List.of(queue)), CLOCK);

    private static WaitlistQueue queueOfKind() {
        WaitlistQueue queue = mock(WaitlistQueue.class);
        when(queue.kind()).thenReturn(WaitlistKind.COURSE_SECTION);
        return queue;
    }

    private List<String> namesWith(boolean withFreeSeat) {
        when(queue.findQueues(null, null)).thenReturn(List.of(
                new WaitlistQueueSnapshot(1L, "Free seat and waiting", "2026", 10, 8, 3, null),
                new WaitlistQueueSnapshot(2L, "Full and waiting", "2026", 10, 10, 3, null),
                new WaitlistQueueSnapshot(3L, "Free seat and nobody waiting", "2026", 10, 8, 0, null),
                new WaitlistQueueSnapshot(4L, "Without capacity", "2026", null, 8, 3, null)));
        return lister.list(null, null, null, withFreeSeat, null, 0, 100).items().stream()
                .map(WaitlistQueueSummaryResponse::name)
                .toList();
    }

    @Test
    void withoutTheFilterEveryQueueIsListed() {
        assertThat(namesWith(false)).hasSize(4);
    }

    @Test
    void withFreeSeatKeepsOnlyQueuesWithFreeSeatsAndPeopleWaiting() {
        assertThat(namesWith(true)).containsExactly("Free seat and waiting");
    }
}
