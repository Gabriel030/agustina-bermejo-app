package com.red_escuela.backend.demo;

import com.red_escuela.backend.identity.api.CohortResponsibleAssigner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class DemoAcademicOfferSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 20;

    private static final int CREDITS_PER_SUBJECT = 5;
    private static final int SUBJECTS_PER_TERM_HALF = 3;

    private final DemoSeedSession session;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    private final CohortResponsibleAssigner preceptorAssigner;
    private final Map<String, Long> subjectIdsByName = new LinkedHashMap<>();
    private long leadTeacherId;
    private final Map<DemoEvaluationRegime, Long> schemeIdsByRegime = new java.util.EnumMap<>(DemoEvaluationRegime.class);
    private int subjectOrdinal;

    public DemoAcademicOfferSeedStep(DemoSeedSession session, org.springframework.jdbc.core.JdbcTemplate jdbcTemplate,
                                      CohortResponsibleAssigner preceptorAssigner) {
        this.session = session;
        this.preceptorAssigner = preceptorAssigner;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "oferta académica";
    }

    @Override
    public void seed(DemoDataset dataset) {
        subjectIdsByName.clear();
        leadTeacherId = findLeadTeacherId();
        schemeIdsByRegime.clear();
        subjectOrdinal = 0;
        for (DemoEvaluationRegime regime : DemoEvaluationRegime.values()) {
            schemeIdsByRegime.put(regime, findOrCreateScheme(regime));
        }
        List<DemoCatalog.ProgramSpec> programs = dataset.programs();
        for (int programIndex = 0; programIndex < programs.size(); programIndex++) {
            seedProgram(programs.get(programIndex), programIndex, programIndex == 0);
        }
        for (DemoCatalog.CourseSpec course : dataset.courses()) {
            seedCourse(course);
        }
        DemoCatalog.UNLINKED_SUBJECTS.forEach(this::seedUnlinkedSubject);
    }

    private void seedUnlinkedSubject(DemoCatalog.UnlinkedSubjectSpec spec) {
        if (session.findIdByName(session.api().get(DemoPersona.ADMIN, "/subjects"), spec.name()) != null) {
            return;
        }
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("name", spec.name());
        draft.put("code", spec.code());
        draft.put("weeklyHours", 3);
        draft.put("gradeMode", "NUMERIC");
        draft.put("evaluationSchemeId", schemeIdsByRegime.get(DemoEvaluationRegime.at(0)));
        long subjectId = session.api().post(DemoPersona.ADMIN, "/subjects", draft).get("id").asLong();
        if (spec.state() == DemoCatalog.UnlinkedSubjectState.DRAFT) {
            return;
        }
        session.api().post(DemoPersona.ADMIN, "/subjects/" + subjectId + "/submit-for-approval", null);
        switch (spec.state()) {
            case ACTIVE -> session.api().post(DemoPersona.DIRECTOR, "/subjects/" + subjectId + "/approve", null);
            case REJECTED -> session.api().post(DemoPersona.DIRECTOR, "/subjects/" + subjectId + "/reject",
                    Map.of("reason", spec.rejectionReason()));
            default -> { }
        }
    }

    private long findPreceptorId() {
        return jdbcTemplate.queryForObject("select id from person where username = 'preceptor.demo'", Long.class);
    }

    private long findCoursePreceptorId() {
        return jdbcTemplate.queryForObject("select id from person where username = 'preceptor2.demo'", Long.class);
    }

    private long findLeadTeacherId() {
        for (JsonNode instructor : session.api().get(DemoPersona.ADMIN, "/instructors")) {
            if (DemoPersona.TEACHER_FULL_NAME.equals(instructor.path("name").asString(""))) {
                return instructor.get("id").asLong();
            }
        }
        throw new IllegalStateException("No existe el perfil de docente de " + DemoPersona.TEACHER);
    }

    private long findOrCreateScheme(DemoEvaluationRegime regime) {
        Long existing = session.findIdByName(session.api().get(DemoPersona.DIRECTOR, "/evaluation-schemes"), regime.schemeName());
        if (existing != null) {
            return existing;
        }
        return session.api().post(DemoPersona.DIRECTOR, "/evaluation-schemes", regime.schemeRequest()).get("id").asLong();
    }

    private void ensureHolidaysLoaded(int year) {
        String prefix = year + "-";
        for (JsonNode holiday : session.api().get(DemoPersona.ADMIN, "/holidays")) {
            if (holiday.path("date").asString("").startsWith(prefix)) {
                return;
            }
        }
        session.api().post(DemoPersona.ADMIN, "/holidays",
                Map.of("date", year + "-05-01", "name", "Día del Trabajador", "type", "NATIONAL"));
    }

    private long findOrCreateAnnualTerm(int year) {
        for (JsonNode term : session.api().get(DemoPersona.ADMIN, "/terms")) {
            if (term.path("year").asInt() == year && "ANNUAL".equals(term.path("type").asString(""))
                    && "ACTIVE".equals(term.path("status").asString(""))) {
                return term.get("id").asLong();
            }
        }
        ensureHolidaysLoaded(year);
        Map<String, Object> term = new LinkedHashMap<>();
        term.put("year", year);
        term.put("description", "Ciclo lectivo " + year);
        term.put("type", "ANNUAL");
        term.put("startDate", year + "-03-01T00:00:00");
        term.put("endDate", year + "-12-20T00:00:00");
        term.put("enrollmentStart", (year - 1) + "-12-01T00:00:00");
        term.put("enrollmentEnd", year + "-12-20T00:00:00");
        long termId = session.api().post(DemoPersona.ADMIN, "/terms", term).get("id").asLong();
        session.api().post(DemoPersona.ADMIN, "/terms/" + termId + "/enrollment/open", null);
        return termId;
    }

    private void seedProgram(DemoCatalog.ProgramSpec spec, int programIndex, boolean assignPreceptor) {
        if (session.findIdByName(session.api().get(DemoPersona.ADMIN, "/programs"), spec.name()) != null) {
            throw new IllegalStateException("La carrera " + spec.name() + " ya existe sin el marcador de la demo");
        }
        int subjectCount = spec.subjectsByYear().stream().mapToInt(List::size).sum();
        Map<String, Object> program = new LinkedHashMap<>();
        program.put("name", spec.name());
        program.put("totalYears", spec.totalYears());
        program.put("totalCreditsRequired", subjectCount * CREDITS_PER_SUBJECT);
        program.put("price", Map.of("amount", spec.monthlyPrice().toPlainString(), "currency", "ARS"));
        program.put("enrollmentFeeAmount", Map.of("amount", spec.enrollmentFee().toPlainString(), "currency", "ARS"));
        long programId = session.api().post(DemoPersona.ADMIN, "/programs", program).get("id").asLong();
        session.programIdsByName().put(spec.name(), programId);
        long termId = findOrCreateAnnualTerm(2026);
        long cycleId = createCycle("programId", programId, termId);
        Map<String, Long> programSubjectIdsByName = new LinkedHashMap<>();
        for (int yearIndex = 0; yearIndex < spec.subjectsByYear().size(); yearIndex++) {
            List<String> subjects = spec.subjectsByYear().get(yearIndex);
            for (int position = 0; position < subjects.size(); position++) {
                DemoEvaluationRegime regime = DemoEvaluationRegime.at(yearIndex == 0 ? programIndex * DemoEnrollmentSeedStep.SECTIONS_PER_STUDENT + position : subjectOrdinal);
                long subjectId = findOrCreateSubject(subjects.get(position), regime);
                programSubjectIdsByName.put(subjects.get(position), linkSubject(programId, subjectId, yearIndex + 1, position));
                long sectionId = createProgramSection(cycleId, subjectId);
                if (yearIndex == 0) {
                    if (assignPreceptor) {
                        long preceptorId = findPreceptorId();
                        preceptorAssigner.assignToSubjectSection(sectionId, List.of(preceptorId), preceptorId);
                    }
                    session.firstYearSectionIdsByProgram().computeIfAbsent(spec.name(), name -> new ArrayList<>()).add(sectionId);
                }
            }
        }
        approveCycle(cycleId);
        seedPrerequisites(programSubjectIdsByName);
    }

    private long findOrCreateSubject(String name, DemoEvaluationRegime regime) {
        Long cached = subjectIdsByName.get(name);
        if (cached != null) {
            return cached;
        }
        Long existing = session.findIdByName(session.api().get(DemoPersona.ADMIN, "/subjects"), name);
        if (existing != null) {
            subjectIdsByName.put(name, existing);
            return existing;
        }
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("name", name);
        draft.put("code", subjectCode(name));
        draft.put("weeklyHours", 4);
        draft.put("gradeMode", "NUMERIC");
        draft.put("evaluationSchemeId", schemeIdsByRegime.get(regime));
        draft.put("periodType", regime.periodType());
        long subjectId = session.api().post(DemoPersona.ADMIN, "/subjects", draft).get("id").asLong();
        session.api().post(DemoPersona.ADMIN, "/subjects/" + subjectId + "/submit-for-approval", null);
        session.api().post(DemoPersona.DIRECTOR, "/subjects/" + subjectId + "/approve", null);
        subjectIdsByName.put(name, subjectId);
        subjectOrdinal++;
        return subjectId;
    }

    static String subjectCode(String name) {
        int position = DemoCatalog.distinctSubjectNames().indexOf(name);
        String sequence = Integer.toString(position + 1, 36).toUpperCase(java.util.Locale.ROOT);
        return "S" + "0".repeat(3 - sequence.length()) + sequence;
    }

    private long linkSubject(long programId, long subjectId, int curricularYear, int position) {
        Map<String, Object> link = new LinkedHashMap<>();
        link.put("subjectId", subjectId);
        link.put("category", "MANDATORY");
        link.put("curricularYear", curricularYear);
        link.put("curricularTerm", position < SUBJECTS_PER_TERM_HALF ? "FIRST" : "SECOND");
        link.put("credits", CREDITS_PER_SUBJECT);
        return session.api().post(DemoPersona.ADMIN, "/programs/" + programId + "/subjects", link).get("id").asLong();
    }

    private long createCycle(String ownerKey, long ownerId, long termId) {
        return session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles", Map.of(ownerKey, ownerId, "termId", termId)).get("id").asLong();
    }

    private long createProgramSection(long cycleId, long subjectId) {
        Map<String, Object> section = new LinkedHashMap<>();
        section.put("name", "Comisión A");
        section.put("subjectId", subjectId);
        section.put("capacity", 30);
        section.put("shift", "MORNING");
        long sectionId = session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles/" + cycleId + "/sections", section).asLong();
        session.api().post(DemoPersona.ADMIN, "/program-sections/" + sectionId + "/instructors",
                Map.of("instructorId", leadTeacherId, "role", "LEAD"));
        return sectionId;
    }

    private void approveCycle(long cycleId) {
        session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles/" + cycleId + "/submit", null);
        session.api().post(DemoPersona.DIRECTOR, "/academic-offering-cycles/" + cycleId + "/approve", null);
    }

    private void seedPrerequisites(Map<String, Long> programSubjectIdsByName) {
        programSubjectIdsByName.forEach((subjectName, programSubjectId) -> {
            String prerequisiteName = DemoCatalog.prerequisiteOf(subjectName);
            Long prerequisiteId = prerequisiteName == null ? null : programSubjectIdsByName.get(prerequisiteName);
            if (prerequisiteId != null) {
                session.api().post(DemoPersona.ADMIN, "/program-subjects/" + programSubjectId + "/prerequisites",
                        Map.of("prerequisiteProgramSubjectId", prerequisiteId, "requirementType", "APPROVED"));
            }
        });
    }

    private void seedCourse(DemoCatalog.CourseSpec spec) {
        long termId = findOrCreateAnnualTerm(spec.termYear());
        Map<String, Object> course = new LinkedHashMap<>();
        course.put("name", spec.name());
        course.put("termId", termId);
        course.put("schedule", spec.schedule());
        course.put("capacity", spec.capacity());
        course.put("price", Map.of("amount", spec.price().toPlainString(), "currency", "ARS"));
        course.put("durationMonths", spec.durationMonths());
        course.put("teachingMode", spec.teachingMode());
        long preceptorId = findCoursePreceptorId();
        course.put("responsiblePreceptorIds", List.of(preceptorId));
        long courseId = session.api().post(DemoPersona.ADMIN, "/courses", course).get("id").asLong();
        session.courseIdsByName().put(spec.name(), courseId);
        long cycleId = createCycle("courseId", courseId, termId);
        int order = 1;
        for (String module : spec.subjects()) {
            DemoEvaluationRegime regime = DemoEvaluationRegime.at((int) (order + courseId));
            long moduleId = session.api().post(DemoPersona.ADMIN, "/courses/" + courseId + "/subjects",
                    Map.of("name", module, "sortOrder", order++, "evaluationSchemeId", schemeIdsByRegime.get(regime), "periodType", regime.periodType())).get("id").asLong();
            Map<String, Object> section = new LinkedHashMap<>();
            section.put("name", "Comisión única");
            section.put("courseSubjectId", moduleId);
            section.put("capacity", spec.capacity());
            section.put("shift", "MORNING");
            long sectionId = session.api().post(DemoPersona.ADMIN, "/academic-offering-cycles/" + cycleId + "/sections", section).asLong();
            session.api().post(DemoPersona.ADMIN, "/course-sections/" + sectionId + "/instructors",
                    Map.of("instructorId", leadTeacherId, "role", "LEAD"));
            preceptorAssigner.assignToCourseSection(sectionId, List.of(preceptorId), preceptorId);
        }
        approveCycle(cycleId);
    }
}
