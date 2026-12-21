package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.time.ApplicationTime;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
@Profile("demo")
public class DemoPlanTransitionSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 110;

    private static final String ISSUER = "Dirección General de Cultura y Educación";
    private static final String CURRENT_RESOLUTION = "854/16";
    private static final String NEW_RESOLUTION = "5308/24";

    private final DemoSeedSession session;

    public DemoPlanTransitionSeedStep(DemoSeedSession session) {
        this.session = session;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "resoluciones académicas y mapeo entre planes";
    }

    @Override
    public void seed(DemoDataset dataset) {
        if (resolutionExists(NEW_RESOLUTION)) {
            return;
        }
        LocalDate today = ApplicationTime.today();
        String programName = dataset.programs().getFirst().name();
        long programId = session.programIdsByName().get(programName);
        long currentPlanId = activePlanOf(programId);
        long currentResolutionId = createResolution(CURRENT_RESOLUTION, today.minusYears(8), today.minusYears(8), null);
        session.api().put(DemoPersona.DIRECTOR, "/curriculum-plans/" + currentPlanId, Map.of("resolutionId", currentResolutionId));
        long newResolutionId = createResolution(NEW_RESOLUTION, today.minusMonths(2), today.plusMonths(3),
                "Quienes ya cursan pueden terminar por el diseño anterior o pasar al nuevo con el mapeo publicado.");
        Map<String, Object> newPlan = new LinkedHashMap<>();
        newPlan.put("name", programName + " - Resolución " + NEW_RESOLUTION);
        newPlan.put("validFrom", today.plusMonths(3).toString());
        newPlan.put("copyFromPlanId", currentPlanId);
        newPlan.put("resolutionId", newResolutionId);
        long newPlanId = session.api().post(DemoPersona.DIRECTOR, "/programs/" + programId + "/curriculum-plans", newPlan)
                .get("id").asLong();
        long mappingId = session.api().get(DemoPersona.DIRECTOR, "/curriculum-plans/" + newPlanId + "/mappings")
                .get(0).get("id").asLong();
        session.api().post(DemoPersona.DIRECTOR, "/curriculum-plan-mappings/" + mappingId + "/publish", null);
    }

    private boolean resolutionExists(String number) {
        JsonNode resolutions = session.api().get(DemoPersona.DIRECTOR, "/academic-resolutions");
        return StreamSupport.stream(resolutions.spliterator(), false)
                .anyMatch(resolution -> number.equals(resolution.get("number").asString()));
    }

    private long activePlanOf(long programId) {
        JsonNode plans = session.api().get(DemoPersona.DIRECTOR, "/programs/" + programId + "/curriculum-plans");
        return StreamSupport.stream(plans.spliterator(), false)
                .filter(plan -> "ACTIVE".equals(plan.get("status").asString()))
                .findFirst()
                .orElseThrow()
                .get("id").asLong();
    }

    private long createResolution(String number, LocalDate issuedOn, LocalDate effectiveFrom, String transitionClause) {
        Map<String, Object> resolution = new LinkedHashMap<>();
        resolution.put("number", number);
        resolution.put("issuer", ISSUER);
        resolution.put("issuedOn", issuedOn.toString());
        resolution.put("effectiveFrom", effectiveFrom.toString());
        resolution.put("transitionClause", transitionClause);
        return session.api().post(DemoPersona.DIRECTOR, "/academic-resolutions", resolution).get("id").asLong();
    }
}
