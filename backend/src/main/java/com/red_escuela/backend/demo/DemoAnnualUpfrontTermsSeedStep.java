package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.Map;

@Component
@Profile("demo")
public class DemoAnnualUpfrontTermsSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 160;
    public static final int PUBLISHED_VERSION = 2;

    static final String TERMS_TEXT = "Si pagás el año completo por adelantado y te das de baja o egresás antes de diciembre, "
            + "no se te devuelve ni se te acredita nada: el pago anticipado es un beneficio que ya usaste. "
            + "Si el instituto cierra la comisión o cancela la cursada, se te devuelve lo que pagaste por los meses que no se dictaron.";

    private static final String VERSIONS_PATH = "/annual-upfront-terms/versions";

    private final DemoSeedSession session;
    private final CurrentBillingModePort billingMode;

    public DemoAnnualUpfrontTermsSeedStep(DemoSeedSession session, CurrentBillingModePort billingMode) {
        this.session = session;
        this.billingMode = billingMode;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "términos del pago anual";
    }

    @Override
    public void seed(DemoDataset dataset) {
        if (billingMode.currentMode() != BillingMode.FULL || isPublished()) {
            return;
        }
        session.api().post(DemoPersona.DIRECTOR, VERSIONS_PATH, Map.of("text", TERMS_TEXT));
    }

    private boolean isPublished() {
        for (JsonNode version : session.api().get(DemoPersona.DIRECTOR, VERSIONS_PATH)) {
            if (version.path("versionNumber").asInt() >= PUBLISHED_VERSION) {
                return true;
            }
        }
        return false;
    }
}
