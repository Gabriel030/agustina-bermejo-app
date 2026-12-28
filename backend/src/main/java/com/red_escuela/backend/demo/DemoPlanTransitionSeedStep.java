package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.time.ApplicationTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
@Profile("demo")
public class DemoPlanTransitionSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 110;

    private static final String ISSUER = "Dirección General de Cultura y Educación";
    private static final String CURRENT_RESOLUTION = "1010/22";
    private static final String NEW_RESOLUTION = "2020/25";
    private static final String REMOVED_SUBJECT = "Historia de la Educación Argentina";
    private static final String ADDED_SUBJECT = "Taller de Escritura Académica";
    private static final String REPLACED_SUBJECT = "Literatura Infantil";
    private static final String REPLACEMENT_SUBJECT = "Literatura Infantil y Juvenil";
    private static final String REPLACEMENT_CODE = "N001";
    private static final String ADDED_CODE = "N002";
    private static final int REPLACEMENT_WEEKLY_HOURS = 6;
    private static final String NOW_ANNUAL_SUBJECT = "Pedagogía";
    private static final String MOVED_SUBJECT = "Psicología Educacional";
    private static final String SUBJECT_WITH_NEW_PREREQUISITE = "Didáctica del Nivel Inicial";
    private static final int CREDITS_PER_SUBJECT = 5;

    private final DemoSeedSession session;
    private final JdbcTemplate jdbcTemplate;
    private final DemoPlanTransitionStudentsSeeder studentsSeeder;

    public DemoPlanTransitionSeedStep(DemoSeedSession session, JdbcTemplate jdbcTemplate,
                                      DemoPlanTransitionStudentsSeeder studentsSeeder) {
        this.session = session;
        this.jdbcTemplate = jdbcTemplate;
        this.studentsSeeder = studentsSeeder;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "resoluciones académicas, mapeo entre planes y alumnos del pase";
    }

    @Override
    public void seed(DemoDataset dataset) {
        String programName = dataset.programs().getFirst().name();
        if (!resolutionExists(NEW_RESOLUTION)) {
            seedResolutionsAndMapping(programName);
        }
        long currentPlanId = planIdOfResolution(CURRENT_RESOLUTION);
        long newPlanId = planIdOfResolution(NEW_RESOLUTION);
        studentsSeeder.seedStudents(programName, currentPlanId);
        refreshPreviewOfTheBatch(currentPlanId, newPlanId);
    }

    private long planIdOfResolution(String resolutionNumber) {
        return jdbcTemplate.queryForObject("""
                select cp.id from curriculum_plan cp join academic_resolution ar on ar.id = cp.resolution_id
                where ar.number = ?
                """, Long.class, resolutionNumber);
    }

    private void refreshPreviewOfTheBatch(long currentPlanId, long newPlanId) {
        List<Long> batchIds = jdbcTemplate.queryForList(
                "select id from plan_transition_batch where from_plan_id = ? and to_plan_id = ? order by id", Long.class,
                currentPlanId, newPlanId);
        long batchId = batchIds.isEmpty() ? createBatch(currentPlanId, newPlanId) : batchIds.getFirst();
        session.api().post(DemoPersona.DIRECTOR, "/plan-transition-batches/" + batchId + "/preview", null);
    }

    private long createBatch(long currentPlanId, long newPlanId) {
        Map<String, Object> batch = new LinkedHashMap<>();
        batch.put("fromPlanId", currentPlanId);
        batch.put("toPlanId", newPlanId);
        batch.put("notes", "Vista previa de demostración del pase a la resolución " + NEW_RESOLUTION);
        return session.api().post(DemoPersona.DIRECTOR, "/plan-transition-batches", batch).get("id").asLong();
    }

    private void seedResolutionsAndMapping(String programName) {
        LocalDate today = ApplicationTime.today();
        long programId = session.programIdsByName().get(programName);
        long currentPlanId = activePlanOf(programId);
        long currentResolutionId = createResolution(CURRENT_RESOLUTION, today.minusYears(4), today.minusYears(4), null);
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
        changeNewPlan(newPlanId);
        long mappingId = session.api().get(DemoPersona.DIRECTOR, "/curriculum-plans/" + newPlanId + "/mappings")
                .get(0).get("id").asLong();
        session.api().post(DemoPersona.DIRECTOR, "/curriculum-plan-mappings/" + mappingId + "/refresh-proposals", null);
        List<Map<String, Object>> decisions = decisionsFor(mappingId);
        session.api().put(DemoPersona.DIRECTOR, "/curriculum-plan-mappings/" + mappingId + "/items", Map.of("items", decisions));
        session.api().post(DemoPersona.ADMIN, "/curriculum-plan-mappings/" + mappingId + "/submit", null);
        session.api().post(DemoPersona.DIRECTOR, "/curriculum-plan-mappings/" + mappingId + "/publish", null);
    }

    private void changeNewPlan(long newPlanId) {
        Map<String, JsonNode> entries = entriesByName(newPlanId);
        long replacementSubjectId = createApprovedSubject(REPLACEMENT_SUBJECT, REPLACEMENT_CODE);
        deactivateEntry(entries.get(REMOVED_SUBJECT));
        deactivateEntry(entries.get(REPLACED_SUBJECT));
        JsonNode replaced = entries.get(REPLACED_SUBJECT);
        addEntry(newPlanId, replacementSubjectId, replaced.get("curricularYear").asInt(), replaced.get("curricularTerm").asString());
        long addedSubjectId = createApprovedSubject(ADDED_SUBJECT, ADDED_CODE);
        addEntry(newPlanId, addedSubjectId, entries.get(REMOVED_SUBJECT).get("curricularYear").asInt(),
                entries.get(REMOVED_SUBJECT).get("curricularTerm").asString());
        Map<String, Object> annual = new LinkedHashMap<>();
        annual.put("curricularTerm", "ANNUAL");
        annual.put("subjectRecurrence", "ANNUAL");
        session.api().put(DemoPersona.ADMIN, "/program-subjects/" + entries.get(NOW_ANNUAL_SUBJECT).get("id").asLong(), annual);
        session.api().put(DemoPersona.ADMIN, "/program-subjects/" + entries.get(MOVED_SUBJECT).get("id").asLong(),
                Map.of("curricularTerm", "SECOND"));
        session.api().post(DemoPersona.ADMIN,
                "/program-subjects/" + entries.get(SUBJECT_WITH_NEW_PREREQUISITE).get("id").asLong() + "/prerequisites",
                Map.of("prerequisiteProgramSubjectId", entries.get(NOW_ANNUAL_SUBJECT).get("id").asLong(),
                        "requirementType", "APPROVED"));
    }

    private Map<String, JsonNode> entriesByName(long planId) {
        Map<String, JsonNode> entries = new LinkedHashMap<>();
        session.api().get(DemoPersona.ADMIN, "/curriculum-plans/" + planId + "/subjects")
                .forEach(entry -> entries.put(entry.get("subjectName").asString(), entry));
        return entries;
    }

    private void deactivateEntry(JsonNode entry) {
        session.api().post(DemoPersona.ADMIN, "/program-subjects/" + entry.get("id").asLong() + "/deactivate", null);
    }

    private void addEntry(long planId, long subjectId, int curricularYear, String curricularTerm) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("subjectId", subjectId);
        entry.put("category", "MANDATORY");
        entry.put("curricularYear", curricularYear);
        entry.put("curricularTerm", curricularTerm);
        entry.put("credits", CREDITS_PER_SUBJECT);
        session.api().post(DemoPersona.ADMIN, "/curriculum-plans/" + planId + "/subjects", entry);
    }

    private long anyEvaluationSchemeId() {
        JsonNode schemes = session.api().get(DemoPersona.DIRECTOR, "/evaluation-schemes");
        return schemes.get(0).path("id").asLong();
    }

    private long createApprovedSubject(String name, String code) {
        Long existing = session.findIdByName(session.api().get(DemoPersona.ADMIN, "/subjects"), name);
        if (existing != null) {
            return existing;
        }
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("name", name);
        draft.put("code", code);
        draft.put("weeklyHours", REPLACEMENT_WEEKLY_HOURS);
        draft.put("gradeMode", "NUMERIC");
        draft.put("evaluationSchemeId", anyEvaluationSchemeId());
        long subjectId = session.api().post(DemoPersona.ADMIN, "/subjects", draft).get("id").asLong();
        session.api().post(DemoPersona.ADMIN, "/subjects/" + subjectId + "/submit-for-approval", null);
        session.api().post(DemoPersona.DIRECTOR, "/subjects/" + subjectId + "/approve", null);
        return subjectId;
    }

    private long subjectIdByName(String name) {
        return session.findIdByName(session.api().get(DemoPersona.ADMIN, "/subjects"), name);
    }

    private List<Map<String, Object>> decisionsFor(long mappingId) {
        JsonNode mapping = session.api().get(DemoPersona.DIRECTOR, "/curriculum-plan-mappings/" + mappingId);
        long replacedId = subjectIdByName(REPLACED_SUBJECT);
        long replacementId = subjectIdByName(REPLACEMENT_SUBJECT);
        List<Map<String, Object>> decisions = new ArrayList<>();
        for (JsonNode item : mapping.get("items")) {
            boolean replacedRow = item.path("fromSubjectId").asLong(0) == replacedId;
            boolean replacementRow = item.path("toSubjectId").asLong(0) == replacementId;
            if (!replacedRow && !replacementRow) {
                decisions.add(confirmed(item));
            }
        }
        Map<String, Object> equivalent = new LinkedHashMap<>();
        equivalent.put("fromSubjectId", replacedId);
        equivalent.put("toSubjectId", replacementId);
        equivalent.put("kind", "EQUIVALENT");
        equivalent.put("proposed", false);
        equivalent.put("notes", "Mismo contenido con dos horas semanales más: pasa como equivalente.");
        decisions.add(equivalent);
        return decisions;
    }

    private Map<String, Object> confirmed(JsonNode item) {
        Map<String, Object> decision = new LinkedHashMap<>();
        decision.put("fromSubjectId", item.path("fromSubjectId").isNull() ? null : item.path("fromSubjectId").asLong());
        decision.put("toSubjectId", item.path("toSubjectId").isNull() ? null : item.path("toSubjectId").asLong());
        decision.put("kind", item.get("kind").asString());
        decision.put("proposed", false);
        decision.put("carryRegularity", item.get("carryRegularity").asBoolean());
        return decision;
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
