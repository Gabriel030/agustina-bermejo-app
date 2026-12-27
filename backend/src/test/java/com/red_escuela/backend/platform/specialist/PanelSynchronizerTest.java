package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.BrandingImageKind;
import com.red_escuela.backend.platform.domain.BrandingCommandAction;
import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import com.red_escuela.backend.platform.domain.DesiredBrandingCommand;
import com.red_escuela.backend.platform.domain.DesiredFeatureChange;
import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
import com.red_escuela.backend.platform.domain.InstituteHeartbeat;
import com.red_escuela.backend.platform.domain.InstituteHeartbeatReply;
import com.red_escuela.backend.platform.infrastructure.PanelHeartbeatClient;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.client.ResourceAccessException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PanelSynchronizerTest {

    private static final Instant START = Instant.parse("2026-12-11T12:00:00Z");
    private static final InstituteHeartbeat REPORT = new InstituteHeartbeat("2026.12.1", List.of(), List.of());
    private static final DesiredFeatureChange DESIRED = new DesiredFeatureChange(7L, "ANALYTICS", false, "Mantenimiento");

    private final PanelHeartbeatClient client = mock(PanelHeartbeatClient.class);
    private final PanelHeartbeatReportBuilder reportBuilder = mock(PanelHeartbeatReportBuilder.class);
    private final PanelAdminCommandApplier adminApplier = mock(PanelAdminCommandApplier.class);
    private final PanelBrandingApplier brandingApplier = mock(PanelBrandingApplier.class);
    private final PanelFeatureChangeApplier changeApplier = mock(PanelFeatureChangeApplier.class);

    private PanelSynchronizer synchronizerAt(Instant now) {
        when(reportBuilder.build(any(), any(), any())).thenReturn(REPORT);
        return new PanelSynchronizer(client, reportBuilder, changeApplier, adminApplier, brandingApplier, Clock.fixed(now, ZoneOffset.UTC), 300);
    }

    @Test
    void sendsTheReportAndWaitsTheIntervalTheNextTimeItIsCalled() {
        when(client.send(any())).thenReturn(new InstituteHeartbeatReply(300, List.of()));
        PanelSynchronizer synchronizer = synchronizerAt(START);

        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();

        verify(client, times(1)).send(REPORT);
        verifyNoInteractions(changeApplier);
    }

    @Test
    void anUnreachablePanelNeverPropagatesAndIsRetriedAfterTheBackoff() {
        when(client.send(any())).thenThrow(new ResourceAccessException("sin red"));
        PanelSynchronizer synchronizer = synchronizerAt(START);

        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();
        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();

        verify(client, times(1)).send(REPORT);
        verifyNoInteractions(changeApplier);
    }

    @Test
    void anUnexpectedErrorInTheReportIsAlsoContained() {
        when(reportBuilder.build(any(), any(), any())).thenThrow(new IllegalStateException("snapshot no disponible"));
        PanelSynchronizer synchronizer = new PanelSynchronizer(client, reportBuilder, changeApplier, adminApplier, brandingApplier, Clock.fixed(START, ZoneOffset.UTC), 300);

        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();

        verifyNoInteractions(client);
    }

    @Test
    void appliesTheDesiredChangesAndReportsTheOutcomeInTheVeryNextCall() {
        when(client.send(any())).thenReturn(new InstituteHeartbeatReply(300, List.of(DESIRED)), new InstituteHeartbeatReply(300, List.of()));
        when(changeApplier.apply(DESIRED)).thenReturn(FeatureChangeOutcome.applied(7L));
        PanelSynchronizer synchronizer = synchronizerAt(START);

        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();

        verify(client, times(2)).send(REPORT);
        ArgumentCaptor<List<FeatureChangeOutcome>> reported = ArgumentCaptor.forClass(List.class);
        verify(reportBuilder, times(2)).build(reported.capture(), any(), any());
        assertThat(reported.getAllValues().get(0)).isEmpty();
        assertThat(reported.getAllValues().get(1)).containsExactly(FeatureChangeOutcome.applied(7L));
    }

    @Test
    void anOutcomeNotDeliveredIsReportedAgainAndOneDeliveredIsNot() {
        when(client.send(any()))
                .thenReturn(new InstituteHeartbeatReply(300, List.of(DESIRED)))
                .thenThrow(new ResourceAccessException("sin red"))
                .thenReturn(new InstituteHeartbeatReply(300, List.of()))
                .thenReturn(new InstituteHeartbeatReply(300, List.of()));
        when(changeApplier.apply(DESIRED)).thenReturn(FeatureChangeOutcome.rejected(7L, "UNKNOWN_FEATURE"));
        MutableInstant now = new MutableInstant(START);
        when(reportBuilder.build(any(), any(), any())).thenReturn(REPORT);
        PanelSynchronizer synchronizer = new PanelSynchronizer(client, reportBuilder, changeApplier, adminApplier, brandingApplier, now.clock(), 300);

        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();
        now.advanceSeconds(3600);
        synchronizer.synchronizeIfDue();
        now.advanceSeconds(3600);
        synchronizer.synchronizeIfDue();

        ArgumentCaptor<List<FeatureChangeOutcome>> reported = ArgumentCaptor.forClass(List.class);
        verify(reportBuilder, times(4)).build(reported.capture(), any(), any());
        assertThat(reported.getAllValues().get(0)).isEmpty();
        assertThat(reported.getAllValues().get(1)).containsExactly(FeatureChangeOutcome.rejected(7L, "UNKNOWN_FEATURE"));
        assertThat(reported.getAllValues().get(2)).containsExactly(FeatureChangeOutcome.rejected(7L, "UNKNOWN_FEATURE"));
        assertThat(reported.getAllValues().get(3)).isEmpty();
    }

    @Test
    void aFailureWhileApplyingOneChangeIsContainedAndNothingIsReportedForIt() {
        when(client.send(any())).thenReturn(new InstituteHeartbeatReply(300, List.of(DESIRED)), new InstituteHeartbeatReply(300, List.of()));
        when(changeApplier.apply(DESIRED)).thenThrow(new IllegalStateException("base no disponible"));
        MutableInstant now = new MutableInstant(START);
        when(reportBuilder.build(any(), any(), any())).thenReturn(REPORT);
        PanelSynchronizer synchronizer = new PanelSynchronizer(client, reportBuilder, changeApplier, adminApplier, brandingApplier, now.clock(), 300);

        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();
        now.advanceSeconds(3600);
        synchronizer.synchronizeIfDue();

        ArgumentCaptor<List<FeatureChangeOutcome>> reported = ArgumentCaptor.forClass(List.class);
        verify(reportBuilder, times(2)).build(reported.capture(), any(), any());
        assertThat(reported.getAllValues().get(1)).isEmpty();
    }

    @Test
    void brandingCommandsAreAppliedAndTheirOutcomeIsReportedInTheNextHeartbeatUntilItIsDelivered() {
        DesiredBrandingCommand desired = new DesiredBrandingCommand(11L, BrandingImageKind.LIGHT, BrandingCommandAction.SET, "image/svg+xml", new byte[] {1});
        when(client.send(any()))
                .thenReturn(new InstituteHeartbeatReply(300, List.of(), List.of(), List.of(desired)))
                .thenThrow(new ResourceAccessException("sin red"))
                .thenReturn(new InstituteHeartbeatReply(300, List.of()))
                .thenReturn(new InstituteHeartbeatReply(300, List.of()));
        when(brandingApplier.apply(desired)).thenReturn(BrandingCommandOutcome.rejected(11L, "INVALID_IMAGE"));
        MutableInstant now = new MutableInstant(START);
        when(reportBuilder.build(any(), any(), any())).thenReturn(REPORT);
        PanelSynchronizer synchronizer = new PanelSynchronizer(client, reportBuilder, changeApplier, adminApplier, brandingApplier, now.clock(), 300);

        synchronizer.synchronizeIfDue();
        synchronizer.synchronizeIfDue();
        now.advanceSeconds(3600);
        synchronizer.synchronizeIfDue();
        now.advanceSeconds(3600);
        synchronizer.synchronizeIfDue();

        ArgumentCaptor<List<BrandingCommandOutcome>> reported = ArgumentCaptor.forClass(List.class);
        verify(reportBuilder, times(4)).build(any(), any(), reported.capture());
        assertThat(reported.getAllValues().get(0)).isEmpty();
        assertThat(reported.getAllValues().get(1)).containsExactly(BrandingCommandOutcome.rejected(11L, "INVALID_IMAGE"));
        assertThat(reported.getAllValues().get(2)).containsExactly(BrandingCommandOutcome.rejected(11L, "INVALID_IMAGE"));
        assertThat(reported.getAllValues().get(3)).isEmpty();
    }

    @Test
    void aFailureWhileApplyingABrandingCommandIsContainedAndNothingIsReportedForIt() {
        DesiredBrandingCommand desired = new DesiredBrandingCommand(11L, BrandingImageKind.DARK, BrandingCommandAction.REMOVE, null, null);
        when(client.send(any())).thenReturn(new InstituteHeartbeatReply(300, List.of(), List.of(), List.of(desired)), new InstituteHeartbeatReply(300, List.of()));
        when(brandingApplier.apply(desired)).thenThrow(new IllegalStateException("base no disponible"));
        MutableInstant now = new MutableInstant(START);
        when(reportBuilder.build(any(), any(), any())).thenReturn(REPORT);
        PanelSynchronizer synchronizer = new PanelSynchronizer(client, reportBuilder, changeApplier, adminApplier, brandingApplier, now.clock(), 300);

        assertThatCode(synchronizer::synchronizeIfDue).doesNotThrowAnyException();
        now.advanceSeconds(3600);
        synchronizer.synchronizeIfDue();

        ArgumentCaptor<List<BrandingCommandOutcome>> reported = ArgumentCaptor.forClass(List.class);
        verify(reportBuilder, times(2)).build(any(), any(), reported.capture());
        assertThat(reported.getAllValues().get(1)).isEmpty();
    }

    private static final class MutableInstant {

        private Instant current;

        MutableInstant(Instant start) {
            this.current = start;
        }

        void advanceSeconds(long seconds) {
            current = current.plusSeconds(seconds);
        }

        Clock clock() {
            return new Clock() {
                @Override
                public java.time.ZoneId getZone() {
                    return ZoneOffset.UTC;
                }

                @Override
                public Clock withZone(java.time.ZoneId zone) {
                    return this;
                }

                @Override
                public Instant instant() {
                    return current;
                }
            };
        }
    }
}
