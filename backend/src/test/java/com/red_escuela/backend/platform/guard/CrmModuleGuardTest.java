package com.red_escuela.backend.platform.guard;

import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.platform.api.FeatureQuery;
import com.red_escuela.backend.platform.domain.FeatureSnapshot;
import com.red_escuela.backend.platform.domain.FeatureState;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CrmModuleGuardTest {

    @RequiresModule(RequiresModule.CRM)
    static class CrmEndpoints {
    }

    @RequiresModule(RequiresModule.CRM_COLLECTION)
    static class CrmCollectionEndpoints {
    }

    private static ModuleGuard guardWith(boolean crmEnabled, BillingMode billingMode) {
        FeatureSnapshotHolder holder = Mockito.mock(FeatureSnapshotHolder.class);
        Mockito.when(holder.current()).thenReturn(new FeatureSnapshot(Map.of(
                FeatureCode.BILLING, FeatureState.billing(billingMode, 0),
                FeatureCode.CRM, new FeatureState(crmEnabled, null, 0)), Instant.parse("2026-12-21T12:00:00Z")));
        return new ModuleGuard(new BillingModeGate(holder), new FeatureQuery(holder));
    }

    private static boolean permits(ModuleGuard guard, Class<?> annotated) {
        return guard.permits(annotated.getAnnotation(RequiresModule.class));
    }

    @Test
    void crmEndpointsFollowTheCrmSwitchAndIgnoreBilling() {
        assertThat(permits(guardWith(true, BillingMode.OFF), CrmEndpoints.class)).isTrue();
        assertThat(permits(guardWith(false, BillingMode.FULL), CrmEndpoints.class)).isFalse();
    }

    @Test
    void collectionNeedsTheCrmSwitchAndBillingTogether() {
        assertThat(permits(guardWith(true, BillingMode.MIRROR), CrmCollectionEndpoints.class)).isTrue();
        assertThat(permits(guardWith(true, BillingMode.OFF), CrmCollectionEndpoints.class)).isFalse();
        assertThat(permits(guardWith(false, BillingMode.FULL), CrmCollectionEndpoints.class)).isFalse();
    }

    @Test
    void aSnapshotWithoutTheCrmRowTreatsTheModuleAsOff() {
        FeatureSnapshotHolder holder = Mockito.mock(FeatureSnapshotHolder.class);
        Mockito.when(holder.current()).thenReturn(new FeatureSnapshot(Map.of(), Instant.parse("2026-12-21T12:00:00Z")));
        ModuleGuard guard = new ModuleGuard(new BillingModeGate(holder), new FeatureQuery(holder));

        assertThat(permits(guard, CrmEndpoints.class)).isFalse();
    }
}
