package com.red_escuela.backend.platform.guard;

import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.platform.api.FeatureQuery;
import com.red_escuela.backend.platform.domain.FeatureSnapshot;
import com.red_escuela.backend.platform.domain.FeatureState;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.module.RequiresModule;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ChatModuleGuardTest {

    @RequiresModule(RequiresModule.CHAT)
    static class ChatEndpoints {
    }

    private static ModuleGuard guardWith(Map<FeatureCode, FeatureState> states) {
        FeatureSnapshotHolder holder = Mockito.mock(FeatureSnapshotHolder.class);
        Mockito.when(holder.current()).thenReturn(new FeatureSnapshot(states, Instant.parse("2026-12-24T12:00:00Z")));
        return new ModuleGuard(new BillingModeGate(holder), new FeatureQuery(holder));
    }

    private static boolean permits(ModuleGuard guard) {
        return guard.permits(ChatEndpoints.class.getAnnotation(RequiresModule.class));
    }

    @Test
    void chatEndpointsFollowTheChatSwitch() {
        assertThat(permits(guardWith(Map.of(FeatureCode.CHAT, new FeatureState(true, null, 0))))).isTrue();
        assertThat(permits(guardWith(Map.of(FeatureCode.CHAT, new FeatureState(false, null, 0))))).isFalse();
    }

    @Test
    void chatIgnoresTheCrmSwitch() {
        Map<FeatureCode, FeatureState> states = Map.of(
                FeatureCode.CHAT, new FeatureState(true, null, 0),
                FeatureCode.CRM, new FeatureState(false, null, 0));

        assertThat(permits(guardWith(states))).isTrue();
    }

    @Test
    void aSnapshotWithoutTheChatRowTreatsTheModuleAsOff() {
        assertThat(permits(guardWith(Map.of()))).isFalse();
    }
}
