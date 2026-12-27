package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthThresholds;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HealthSettingsTest {

    @Test
    void defaultSettingsBuildTheThresholdsOfTheSpec() {
        assertThat(new HealthSettings().thresholds()).isEqualTo(HealthThresholds.defaults());
    }
}
