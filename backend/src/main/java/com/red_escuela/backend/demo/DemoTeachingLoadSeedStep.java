package com.red_escuela.backend.demo;

import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

@Component
@Profile("demo")
public class DemoTeachingLoadSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 100;

    static final int EXTRA_PROGRAM_SECTIONS_KEPT = 1;
    static final int COURSE_SECTIONS_KEPT = 1;
    private static final String SECOND_DEMO_TEACHER_NAME = "Docente Demo 2";

    private final DemoSeedSession session;
    private final JdbcTemplate jdbcTemplate;

    public DemoTeachingLoadSeedStep(DemoSeedSession session, JdbcTemplate jdbcTemplate) {
        this.session = session;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "carga docente";
    }

    @Override
    public void seed(DemoDataset dataset) {
        long demoTeacherId = 0;
        List<Long> otherTeacherIds = new ArrayList<>();
        for (JsonNode instructor : session.api().get(DemoPersona.ADMIN, "/instructors")) {
            String name = instructor.path("name").asString("");
            if (DemoPersona.TEACHER_FULL_NAME.equals(name)) {
                demoTeacherId = instructor.get("id").asLong();
            } else if (!SECOND_DEMO_TEACHER_NAME.equals(name)) {
                otherTeacherIds.add(instructor.get("id").asLong());
            }
        }
        if (demoTeacherId == 0 || otherTeacherIds.isEmpty()) {
            return;
        }
        List<Long> firstProgramSectionIds = firstProgramFirstYearSectionIds(dataset);
        redistribute("subject_section_instructor", "program_section_id", demoTeacherId, otherTeacherIds, firstProgramSectionIds, EXTRA_PROGRAM_SECTIONS_KEPT);
        redistribute("course_section_instructor", "course_section_id", demoTeacherId, otherTeacherIds, List.of(), COURSE_SECTIONS_KEPT);
    }

    private List<Long> firstProgramFirstYearSectionIds(DemoDataset dataset) {
        List<Long> pinned = new ArrayList<>(session.enrolledSectionIdsOf(dataset.programs().get(0).name()));
        if (dataset.programs().size() > 1) {
            pinned.add(session.enrolledSectionIdsOf(dataset.programs().get(1).name()).get(0));
        }
        return pinned;
    }

    private void redistribute(String table, String sectionColumn, long demoTeacherId, List<Long> otherTeacherIds, List<Long> pinnedSectionIds, int extraKept) {
        List<java.util.Map<String, Object>> assignments = jdbcTemplate.queryForList(
                "select id, " + sectionColumn + " as section_id from " + table + " where instructor_id = ? and role = 'LEAD' order by id", demoTeacherId);
        int extraKeptSoFar = 0;
        int redistributed = 0;
        for (java.util.Map<String, Object> assignment : assignments) {
            long sectionId = ((Number) assignment.get("section_id")).longValue();
            if (pinnedSectionIds.contains(sectionId)) {
                continue;
            }
            if (extraKeptSoFar < extraKept) {
                extraKeptSoFar++;
                continue;
            }
            long target = otherTeacherIds.get(redistributed++ % otherTeacherIds.size());
            jdbcTemplate.update("update " + table + " set instructor_id = ? where id = ?", target, ((Number) assignment.get("id")).longValue());
        }
    }
}
