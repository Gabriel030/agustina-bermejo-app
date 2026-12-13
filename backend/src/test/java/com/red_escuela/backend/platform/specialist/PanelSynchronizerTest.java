package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import com.red_escuela.backend.platform.infrastructure.PanelHeartbeatClient;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PanelSynchronizerTest {

    private static final Instant START = Instant.parse("2026-12-11T12:00:00Z");
    private static final InstituteHeartbeat REPORT = new InstituteHeartbeat("2026.12.1", List.of());

    private final PanelHeartbeatClient client = mock(PanelHeartbeatClient.class);
    private final PanelHeartbeatReportBuilder reportBuilder = mock(PanelHeartbeatReportBuilder.class);

    private PanelSynchronizer synchronizerAt(Instant now) {
        when(reportBuilder.build()).thenReturn(REPORT);
        return new PanelSynchronizer(client, reportBuilder, Clock.fixed(now, ZoneOffset.UTC), 300);
    }

    @Test
    void sendsTheReportAndWaitsTheIntervalTheNextTimeItIsCalled() {
        when(client.send(any())).thenReturn(new InstituteHeartbeatReply(300));
        PanelSynchronizer synchronizer = synchronizerAt(START);

        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();

        verify(client, times(1)).send(REPORT);
    }

    @Test
    void anUnreachablePanelNeverPropagatesAndIsRetriedAfterTheBackoff() {
        when(client.send(any())).thenThrow(new ResourceAccessException("sin red"));
        PanelSynchronizer synchronizer = synchronizerAt(START);

        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();
        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();

        verify(client, times(1)).send(REPORT);
    }

    @Test
    void anUnexpectedErrorInTheReportIsAlsoContained() {
        when(reportBuilder.build()).thenThrow(new IllegalStateException("snapshot no disponible"));
        PanelSynchronizer synchronizer = new PanelSynchronizer(client, reportBuilder, Clock.fixed(START, ZoneOffset.UTC), 300);

        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();

        verifyNoInteractions(client);
    }
}
