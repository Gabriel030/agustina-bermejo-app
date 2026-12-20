package com.red_escuela.backend.config;

import tools.jackson.databind.JsonNode;
import com.red_escuela.backend.config.infrastructure.DemoApiClient;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import com.red_escuela.backend.identity.api.CohortResponsibleAssigner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Profile("local & demo")
@Order(DemoEducationalSeedRunner.RUN_ORDER)
public class DemoEducationalSeedRunner implements ApplicationRunner {
    public static final int RUN_ORDER = 20;
    public static final String PROGRAM_NAME = "Tecnicatura en Gestión Cultural (Demo)";
    public static final String GRADUATING_PROGRAM_NAME = "Tecnicatura en Producción Escénica (Demo)";
    public static final String COURSE_NAME = "Taller de Fotografía Digital (Demo)";
    public static final String TERM_DESCRIPTION_PREFIX = "Ciclo lectivo ";
    public static final String TERM_DESCRIPTION_SUFFIX = " (Demo)";

    private static final Logger log = LoggerFactory.getLogger(DemoEducationalSeedRunner.class);
    private static final String ADMIN = "administrativo.demo";
    private static final String DIRECTOR = "director.demo";
    private static final String TEACHER = "docente.demo";
    private static final String TEACHER_FULL_NAME = "Docente Demo";
    private static final String REGULAR_STUDENT = "alumno.demo";
    private static final String GRADUATING_STUDENT = "alumno.egreso.demo";
    private static final String COURSE_STUDENT = "alumno.cursos.demo";
    private static final List<String[]> SUBJECTS = List.of(
            new String[] {"Introducción a la Gestión Cultural", "DM01"},
            new String[] {"Políticas Culturales", "DM02"},
            new String[] {"Producción de Eventos", "DM03"});
    private static final String[] GRADUATING_SUBJECT = {"Taller de Dirección Escénica", "DM04"};
    private static final List<String> COURSE_MODULES = List.of("Fundamentos de la imagen", "Composición y luz", "Edición digital");
    private static final int CLASS_COUNT = 4;

    private static final byte[] MEDICAL_CERTIFICATE_PDF =
            "%PDF-1.4\n1 0 obj<</Type/Catalog>>endobj\ntrailer<</Root 1 0 R>>\n%%EOF\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);

    private static final String ABSENCE_LIMITED_SECTION_FRACTION = "0.25";

    private final Environment environment;
    private final JdbcTemplate jdbcTemplate;
    private final CohortResponsibleAssigner preceptorAssigner;

    public DemoEducationalSeedRunner(Environment environment, JdbcTemplate jdbcTemplate, CohortResponsibleAssigner preceptorAssigner) {
        this.environment = environment;
        this.preceptorAssigner = preceptorAssigner;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seedThroughPort(environment.getRequiredProperty("local.server.port", Integer.class));
        } catch (RestClientResponseException failure) {
            log.error("Seed demo educativo incompleto ({} {}): {}. Si el error es de feriados faltantes, cargar los feriados del año del ciclo antes de reintentar. La base queda a medias, recrearla para reintentar",
                    failure.getStatusCode().value(), failure.getStatusText(), failure.getResponseBodyAsString());
        } catch (RuntimeException failure) {
            log.error("Seed demo educativo incompleto: la base queda a medias, recrearla para reintentar", failure);
        }
    }

    public void seedThroughPort(int port) {
        DemoApiClient api = new DemoApiClient(port);
        if (alreadySeeded(api)) {
            return;
        }
        long programId = createProgram(api, PROGRAM_NAME, 15);
        long schemeId = createEvaluationScheme(api);
        List<Long> subjectIds = createActiveSubjects(api, programId, schemeId);
        long termId = createOpenTerm(api);
        long instructorId = findTeacherInstructorId(api);
        long cycleId = createCycle(api, "programId", programId, termId);
        List<Long> sectionIds = createSectionsWithLeadTeacher(api, subjectIds, cycleId, instructorId);
        approveCycle(api, cycleId);
        long regularStudentId = findStudentId(api, REGULAR_STUDENT);
        enrollRegularStudent(api, regularStudentId, programId, termId, sectionIds);
        limitAbsencesOfSection(sectionIds.get(1));
        enrollGraduatingStudent(api, termId, schemeId, instructorId);
        seedLooseCourse(api, termId, schemeId, instructorId);
        log.info("Seed demo educativo creado: carrera={}, ciclo={}, curso={}", PROGRAM_NAME, termDescription(), COURSE_NAME);
    }

    private boolean alreadySeeded(DemoApiClient api) {
        for (JsonNode program : api.get(ADMIN, "/programs")) {
            if (PROGRAM_NAME.equals(program.path("name").asString(""))) {
                return true;
            }
        }
        return false;
    }

    private long createProgram(DemoApiClient api, String name, int totalCredits) {
        return api.post(ADMIN, "/programs", Map.of("name", name, "totalYears", 3, "totalCreditsRequired", totalCredits,
                "price", Map.of("amount", "48000", "currency", "ARS"), "enrollmentFeeAmount", Map.of("amount", "95000", "currency", "ARS"))).get("id").asLong();
    }

    private List<Long> createActiveSubjects(DemoApiClient api, long programId, long schemeId) {
        List<Long> subjectIds = new ArrayList<>();
        for (String[] subject : SUBJECTS) {
            subjectIds.add(createActiveSubjectInProgram(api, programId, subject, schemeId));
        }
        return subjectIds;
    }

    private long createActiveSubjectInProgram(DemoApiClient api, long programId, String[] subject, long schemeId) {
        long subjectId = api.post(ADMIN, "/subjects", subjectDraft(subject, schemeId)).get("id").asLong();
        api.post(ADMIN, "/subjects/" + subjectId + "/submit-for-approval", null);
        api.post(DIRECTOR, "/subjects/" + subjectId + "/approve", null);
        Map<String, Object> link = new LinkedHashMap<>();
        link.put("subjectId", subjectId);
        link.put("category", "MANDATORY");
        link.put("curricularYear", 1);
        link.put("curricularTerm", "FIRST");
        link.put("credits", 5);
        api.post(ADMIN, "/programs/" + programId + "/subjects", link);
        return subjectId;
    }

    private Map<String, Object> subjectDraft(String[] subject, long schemeId) {
        Map<String, Object> draft = new LinkedHashMap<>();
        draft.put("name", subject[0]);
        draft.put("code", subject[1]);
        draft.put("weeklyHours", 4);
        draft.put("gradeMode", "NUMERIC");
        draft.put("evaluationSchemeId", schemeId);
        draft.put("periodType", "QUARTERLY");
        return draft;
    }

    private long createEvaluationScheme(DemoApiClient api) {
        Map<String, Object> scheme = new LinkedHashMap<>();
        scheme.put("name", "Esquema demo: 2 parciales y final");
        scheme.put("examCountExpected", 2);
        scheme.put("hasFinal", true);
        scheme.put("finalWeight", 0.5);
        scheme.put("aggregationMethod", "SIMPLE_AVERAGE");
        scheme.put("minRegularGrade", 4);
        scheme.put("minApprovalGrade", 6);
        return api.post(DIRECTOR, "/evaluation-schemes", scheme).get("id").asLong();
    }

    private static int termYear() {
        return ApplicationTime.today().getYear();
    }

    public static String termDescription() {
        return TERM_DESCRIPTION_PREFIX + termYear() + TERM_DESCRIPTION_SUFFIX;
    }

    private static String termDate(int month, int day) {
        return termDay(month, day) + "T00:00:00";
    }

    private static String termDay(int month, int day) {
        return LocalDate.of(termYear(), month, day).toString();
    }

    long createOpenTerm(DemoApiClient api) {
        int termYear = termYear();
        for (JsonNode existing : api.get(ADMIN, "/terms")) {
            if (termYear == existing.path("year").asInt(0) && "ANNUAL".equals(existing.path("type").asString(""))
                    && "ACTIVE".equals(existing.path("status").asString(""))) {
                log.info("Seed demo educativo reutiliza el ciclo activo {} {} existente (id={})", termYear, "ANNUAL", existing.get("id").asLong());
                return existing.get("id").asLong();
            }
        }
        Map<String, Object> term = new LinkedHashMap<>();
        term.put("year", termYear);
        term.put("description", termDescription());
        term.put("type", "ANNUAL");
        term.put("startDate", termDate(3, 1));
        term.put("endDate", termDate(12, 31));
        term.put("enrollmentStart", termDate(1, 1));
        term.put("enrollmentEnd", termDate(12, 31));
        long termId = api.post(ADMIN, "/terms", term).get("id").asLong();
        api.post(ADMIN, "/terms/" + termId + "/enrollment/open", null);
        return termId;
    }

    private long findTeacherInstructorId(DemoApiClient api) {
        for (JsonNode instructor : api.get(ADMIN, "/instructors")) {
            if (TEACHER_FULL_NAME.equals(instructor.path("name").asString(""))) {
                return instructor.get("id").asLong();
            }
        }
        throw new IllegalStateException("No existe el perfil de docente para " + TEACHER);
    }

    private long createCycle(DemoApiClient api, String ownerKey, long ownerId, long termId) {
        return api.post(ADMIN, "/academic-offering-cycles", Map.of(ownerKey, ownerId, "termId", termId)).get("id").asLong();
    }

    private void approveCycle(DemoApiClient api, long cycleId) {
        api.post(ADMIN, "/academic-offering-cycles/" + cycleId + "/submit", null);
        api.post(DIRECTOR, "/academic-offering-cycles/" + cycleId + "/approve", null);
    }

    private List<Long> createSectionsWithLeadTeacher(DemoApiClient api, List<Long> subjectIds, long cycleId, long instructorId) {
        List<Long> sectionIds = new ArrayList<>();
        for (Long subjectId : subjectIds) {
            sectionIds.add(createSectionWithLeadTeacher(api, subjectId, cycleId, instructorId, "Comisión A"));
        }
        return sectionIds;
    }

    private long createSectionWithLeadTeacher(DemoApiClient api, long subjectId, long cycleId, long instructorId, String name) {
        Map<String, Object> section = new LinkedHashMap<>();
        section.put("name", name);
        section.put("subjectId", subjectId);
        section.put("capacity", 30);
        section.put("shift", "MORNING");
        long sectionId = api.post(ADMIN, "/academic-offering-cycles/" + cycleId + "/sections", section).asLong();
        api.post(ADMIN, "/program-sections/" + sectionId + "/instructors", Map.of("instructorId", instructorId, "role", "LEAD"));
        long preceptorId = findPreceptorId();
        preceptorAssigner.assignToSubjectSection(sectionId, List.of(preceptorId), preceptorId);
        return sectionId;
    }

    private long findPreceptorId() {
        return jdbcTemplate.queryForObject("select id from person where username = 'preceptor.demo'", Long.class);
    }

    private long findStudentId(DemoApiClient api, String username) {
        for (JsonNode student : api.get(ADMIN, "/students?size=100&search=" + username).path("items")) {
            if (student.toString().contains(username)) {
                return student.get("id").asLong();
            }
        }
        throw new IllegalStateException("No existe el alumno " + username);
    }

    private long createOpenCohort(DemoApiClient api, long programId, long termId) {
        long templateId = api.post(DIRECTOR, "/programs/" + programId + "/year-billing-templates", Map.of("termId", termId)).get("id").asLong();
        long preceptorId = jdbcTemplate.queryForObject("select id from person where username = 'preceptor.demo'", Long.class);
        long cohortId = api.post(ADMIN, "/year-billing-templates/" + templateId + "/cohorts",
                Map.of("intake", "FIRST", "admissionStart", "2020-01-01", "admissionEnd", "2099-12-31", "cursadaStart", termDay(3, 1),
                        "responsiblePreceptorIds", List.of(preceptorId))).get("id").asLong();
        jdbcTemplate.update("update program_cohort set opened_at = now() where id = ?", cohortId);
        return cohortId;
    }

    private void enrollRegularStudent(DemoApiClient api, long studentId, long programId, long termId, List<Long> sectionIds) {
        long programEnrollmentId = api.post(ADMIN, "/students/" + studentId + "/program-enrollments",
                Map.of("programId", programId, "cohortId", createOpenCohort(api, programId, termId))).get("id").asLong();
        List<Long> sectionEnrollmentIds = new ArrayList<>();
        for (Long sectionId : sectionIds.subList(0, 2)) {
            sectionEnrollmentIds.add(api.post(ADMIN, "/program-enrollments/" + programEnrollmentId + "/section-enrollments", Map.of("sectionId", sectionId)).get("id").asLong());
        }
        for (int index = 0; index < sectionEnrollmentIds.size(); index++) {
            recordAttendance(api, sectionIds.get(index), sectionEnrollmentIds.get(index));
        }
        api.post(TEACHER, "/section-enrollments/" + sectionEnrollmentIds.get(0) + "/grade-items", Map.of("type", "EXAM", "sequenceNumber", 1, "date", termDate(4, 15), "score", 7));
        justifyFirstAbsence(api, sectionEnrollmentIds.get(0));
    }

    private void limitAbsencesOfSection(long sectionId) {
        jdbcTemplate.update("update subject_section set max_absence_percentage = ?::numeric where id = ?", ABSENCE_LIMITED_SECTION_FRACTION, sectionId);
    }

    private void enrollGraduatingStudent(DemoApiClient api, long termId, long schemeId, long instructorId) {
        long programId = createProgram(api, GRADUATING_PROGRAM_NAME, 5);
        long subjectId = createActiveSubjectInProgram(api, programId, GRADUATING_SUBJECT, schemeId);
        long cycleId = createCycle(api, "programId", programId, termId);
        long sectionId = createSectionWithLeadTeacher(api, subjectId, cycleId, instructorId, "Comisión A");
        approveCycle(api, cycleId);
        long studentId = findStudentId(api, GRADUATING_STUDENT);
        long programEnrollmentId = api.post(ADMIN, "/students/" + studentId + "/program-enrollments",
                Map.of("programId", programId, "cohortId", createOpenCohort(api, programId, termId))).get("id").asLong();
        long sectionEnrollmentId = api.post(ADMIN, "/program-enrollments/" + programEnrollmentId + "/section-enrollments", Map.of("sectionId", sectionId)).get("id").asLong();
        FinalExamBoard board = new FinalExamBoard("subjectId", subjectId, "programSectionEnrollmentId", sectionEnrollmentId, termId, instructorId);
        loadApprovingGrades(api, "/section-enrollments/" + sectionEnrollmentId + "/grade-items", "/program-sections/" + sectionId + "/grade-items/publish", board);
    }

    private record FinalExamBoard(String ownerKey, long ownerId, String registrationKey, long enrollmentId, long termId, long instructorId) {
    }

    private String finalExamDate(DemoApiClient api) {
        LocalDate examDay = recentClassDaysBefore(ApplicationTime.today(), 1, holidayDates(api)).get(0);
        return examDay.atStartOfDay().toString() + ":00";
    }

    private long createFinalExamBoard(DemoApiClient api, FinalExamBoard board) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put(board.ownerKey(), board.ownerId());
        request.put("termId", board.termId());
        request.put("examDate", upcomingExamDate(api));
        long examBoardId = api.post(ADMIN, "/exam-boards", request).get("id").asLong();
        api.post(ADMIN, "/exam-boards/" + examBoardId + "/tribunal", Map.of("instructorId", board.instructorId()));
        api.post(ADMIN, "/exam-boards/" + examBoardId + "/registrations",
                Map.of("examBoardId", examBoardId, board.registrationKey(), board.enrollmentId()));
        jdbcTemplate.update("update exam_board set exam_date = ? where id = ?",
                java.sql.Timestamp.valueOf(LocalDate.parse(finalExamDate(api).substring(0, 10)).atStartOfDay()), examBoardId);
        return examBoardId;
    }

    private String upcomingExamDate(DemoApiClient api) {
        Set<LocalDate> holidays = holidayDates(api);
        LocalDate day = ApplicationTime.today().plusDays(1);
        while (day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY || holidays.contains(day)) {
            day = day.plusDays(1);
        }
        return day.atStartOfDay().toString() + ":00";
    }

    private void loadApprovingGrades(DemoApiClient api, String gradeItemsPath, String publishPath, FinalExamBoard board) {
        api.post(TEACHER, gradeItemsPath, Map.of("type", "EXAM", "sequenceNumber", 1, "date", termDate(6, 10), "score", 7));
        api.post(TEACHER, gradeItemsPath, Map.of("type", "EXAM", "sequenceNumber", 2, "date", termDate(8, 12), "score", 8));
        api.post(TEACHER, publishPath, Map.of("gradeType", "EXAM", "sequenceNumber", 1));
        api.post(TEACHER, publishPath, Map.of("gradeType", "EXAM", "sequenceNumber", 2));
        api.post(TEACHER, gradeItemsPath, Map.of("type", "FINAL", "date", finalExamDate(api), "score", 8,
                "examBoardId", createFinalExamBoard(api, board)));
    }

    private void recordAttendance(DemoApiClient api, long sectionId, long sectionEnrollmentId) {
        List<LocalDate> classDates = recentClassDaysBefore(ApplicationTime.today(), CLASS_COUNT, holidayDates(api));
        for (int index = 0; index < classDates.size(); index++) {
            String status = index == 1 || index == 3 ? "ABSENT" : "PRESENT";
            Map<String, Object> entry = Map.of("enrollmentId", sectionEnrollmentId, "status", status);
            api.post(TEACHER, "/program-sections/" + sectionId + "/attendance", Map.of("classDate", classDates.get(index).toString(), "entries", List.of(entry)));
        }
    }

    private Set<LocalDate> holidayDates(DemoApiClient api) {
        Set<LocalDate> holidays = new HashSet<>();
        for (JsonNode holiday : api.get(ADMIN, "/holidays")) {
            String date = holiday.path("date").asString("");
            if (!date.isBlank()) {
                holidays.add(LocalDate.parse(date));
            }
        }
        return holidays;
    }

    static List<LocalDate> recentClassDaysBefore(LocalDate today, int count, Set<LocalDate> holidays) {
        List<LocalDate> dates = new ArrayList<>();
        LocalDate day = today.minusDays(1);
        while (dates.size() < count) {
            boolean weekend = day.getDayOfWeek() == DayOfWeek.SATURDAY || day.getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!weekend && !holidays.contains(day)) {
                dates.add(0, day);
            }
            day = day.minusDays(1);
        }
        return dates;
    }

    private void justifyFirstAbsence(DemoApiClient api, long sectionEnrollmentId) {
        for (JsonNode record : api.get(REGULAR_STUDENT, "/me/section-enrollments/" + sectionEnrollmentId + "/attendance")) {
            if ("ABSENT".equals(record.path("status").asString(""))) {
                api.postFile(REGULAR_STUDENT, "/me/attendance/" + record.get("id").asLong() + "/justify",
                        "Certificado médico", "certificado.pdf", MEDICAL_CERTIFICATE_PDF);
                return;
            }
        }
    }

    private void seedLooseCourse(DemoApiClient api, long termId, long schemeId, long instructorId) {
        Map<String, Object> course = new LinkedHashMap<>();
        course.put("name", COURSE_NAME);
        course.put("termId", termId);
        course.put("schedule", "Sábados 10:00 a 13:00");
        course.put("capacity", 20);
        course.put("price", Map.of("amount", "15000", "currency", "ARS"));
        course.put("durationMonths", 3);
        long preceptorId = jdbcTemplate.queryForObject("select id from person where username = 'preceptor.demo'", Long.class);
        course.put("responsiblePreceptorIds", List.of(preceptorId));
        long courseId = api.post(ADMIN, "/courses", course).get("id").asLong();
        long cycleId = createCycle(api, "courseId", courseId, termId);
        List<Long> moduleSectionIds = new ArrayList<>();
        List<Long> moduleIds = new ArrayList<>();
        int order = 1;
        for (String module : COURSE_MODULES) {
            long moduleId = api.post(ADMIN, "/courses/" + courseId + "/subjects", Map.of("name", module, "sortOrder", order++, "evaluationSchemeId", schemeId, "periodType", "QUARTERLY")).get("id").asLong();
            moduleIds.add(moduleId);
            Map<String, Object> section = new LinkedHashMap<>();
            section.put("name", "Comisión única");
            section.put("courseSubjectId", moduleId);
            section.put("capacity", 20);
            section.put("shift", "MORNING");
            long sectionId = api.post(ADMIN, "/academic-offering-cycles/" + cycleId + "/sections", section).asLong();
            api.post(ADMIN, "/course-sections/" + sectionId + "/instructors", Map.of("instructorId", instructorId, "role", "LEAD"));
            preceptorAssigner.assignToCourseSection(sectionId, List.of(preceptorId), preceptorId);
            moduleSectionIds.add(sectionId);
        }
        approveCycle(api, cycleId);
        api.post(ADMIN, "/students/" + findStudentId(api, COURSE_STUDENT) + "/course-enrollments", Map.of("courseId", courseId));
        for (int index = 0; index < 2; index++) {
            long sectionId = moduleSectionIds.get(index);
            long sectionEnrollmentId = api.get(TEACHER, "/course-sections/" + sectionId + "/roster").get(0).get("enrollmentId").asLong();
            loadApprovingGrades(api, "/course-section-enrollments/" + sectionEnrollmentId + "/grade-items", "/course-sections/" + sectionId + "/grade-items/publish",
                    new FinalExamBoard("courseSubjectId", moduleIds.get(index), "courseSectionEnrollmentId", sectionEnrollmentId, termId, instructorId));
        }
    }
}
