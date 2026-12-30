package com.red_escuela.backend.demo;

import com.red_escuela.backend.identity.api.DemoStudentIdentityCompleter;
import com.red_escuela.backend.shared.time.ApplicationTime;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
@Profile("demo")
class DemoPlanTransitionStudentsSeeder {

    enum CourseStatus { APPROVED, REGULAR, FAILED, ENROLLED }

    record Situation(int number, boolean outOfTerm, Map<String, CourseStatus> courses, boolean graduationRequestOpen,
                     boolean hasWithdrawnEnrollment) {
    }

    static final String FIRST_YEAR_PEDAGOGY = "Pedagogía";
    static final String GENERAL_DIDACTICS = "Didáctica General";
    static final String EDUCATIONAL_PSYCHOLOGY = "Psicología Educacional";
    static final String ACADEMIC_LITERACY = "Alfabetización Académica";
    static final String TEACHING_PRACTICE_I = "Práctica Docente I";
    static final String REMOVED_SUBJECT = "Historia de la Educación Argentina";
    static final String INITIAL_LEVEL_DIDACTICS = "Didáctica del Nivel Inicial";
    static final String REPLACED_SUBJECT = "Literatura Infantil";
    static final String BODY_AND_MUSIC = "Expresión Corporal y Musical";
    static final String INITIAL_LEVEL_SUBJECT = "Sujeto de la Educación Inicial";
    static final String TEACHING_PRACTICE_II = "Práctica Docente II";
    static final String CONTEMPORARY_ISSUES = "Problemáticas Contemporáneas de la Educación";
    static final String CHILD_DEVELOPMENT = "Juego y Desarrollo Infantil";
    static final String NATURAL_SCIENCES = "Ciencias Naturales en el Nivel Inicial";
    static final String EARLY_MATHEMATICS = "Matemática en el Nivel Inicial";
    static final String SEX_EDUCATION = "Educación Sexual Integral";
    static final String TEACHING_PRACTICE_III = "Práctica Docente III";
    static final String EDUCATIONAL_RESEARCH = "Investigación Educativa";

    private static final List<String> ALL_SUBJECTS = List.of(FIRST_YEAR_PEDAGOGY, GENERAL_DIDACTICS, EDUCATIONAL_PSYCHOLOGY,
            ACADEMIC_LITERACY, TEACHING_PRACTICE_I, REMOVED_SUBJECT, INITIAL_LEVEL_DIDACTICS, REPLACED_SUBJECT,
            BODY_AND_MUSIC, INITIAL_LEVEL_SUBJECT, TEACHING_PRACTICE_II, CONTEMPORARY_ISSUES, CHILD_DEVELOPMENT,
            NATURAL_SCIENCES, EARLY_MATHEMATICS, SEX_EDUCATION, TEACHING_PRACTICE_III, EDUCATIONAL_RESEARCH);
    private static final List<String> FIRST_YEAR_WITHOUT_REMOVED = List.of(FIRST_YEAR_PEDAGOGY, GENERAL_DIDACTICS,
            EDUCATIONAL_PSYCHOLOGY, ACADEMIC_LITERACY, TEACHING_PRACTICE_I);
    private static final List<String> SECOND_YEAR_WITHOUT_REPLACED = List.of(INITIAL_LEVEL_DIDACTICS, BODY_AND_MUSIC,
            INITIAL_LEVEL_SUBJECT, TEACHING_PRACTICE_II, CONTEMPORARY_ISSUES);

    static final String USERNAME_PREFIX = "pase.situacion";
    private static final long FIRST_STUDENT_DNI = 40200001L;
    private static final int OUT_OF_TERM_YEARS_BACK = 4;
    private static final int IN_TERM_YEARS_BACK = 1;
    private static final int FINAL_PASSING_SCORE = 8;

    private final DemoSeedSession session;
    private final JdbcTemplate jdbcTemplate;
    private final DemoStudentIdentityCompleter identityCompleter;

    DemoPlanTransitionStudentsSeeder(DemoSeedSession session, JdbcTemplate jdbcTemplate,
                                     DemoStudentIdentityCompleter identityCompleter) {
        this.session = session;
        this.jdbcTemplate = jdbcTemplate;
        this.identityCompleter = identityCompleter;
    }

    static String usernameOf(int situationNumber) {
        return USERNAME_PREFIX + String.format("%02d", situationNumber);
    }

    static List<Situation> situations() {
        return List.of(
                new Situation(1, false, approved(FIRST_YEAR_WITHOUT_REMOVED), false, false),
                new Situation(3, true, approved(FIRST_YEAR_WITHOUT_REMOVED, SECOND_YEAR_WITHOUT_REPLACED), false, false),
                new Situation(4, true, approved(List.of(FIRST_YEAR_PEDAGOGY, GENERAL_DIDACTICS, REMOVED_SUBJECT)), false, false),
                new Situation(5, true, approved(List.of(FIRST_YEAR_PEDAGOGY, REPLACED_SUBJECT)), false, false),
                new Situation(6, false, approved(List.of(FIRST_YEAR_PEDAGOGY)), false, false),
                new Situation(7, true, withCourse(GENERAL_DIDACTICS, CourseStatus.REGULAR), false, false),
                new Situation(8, true, withCourse(EDUCATIONAL_PSYCHOLOGY, CourseStatus.FAILED), false, false),
                new Situation(9, true, allApprovedExceptRegularFinal(), false, false),
                new Situation(10, true, withCourse(GENERAL_DIDACTICS, CourseStatus.ENROLLED), false, false),
                new Situation(11, true, approved(List.of(FIRST_YEAR_PEDAGOGY, GENERAL_DIDACTICS)), true, false),
                new Situation(12, true, approved(List.of(FIRST_YEAR_PEDAGOGY)), false, true));
    }

    void seedStudents(String programName, long planId) {
        long programId = programIdOf(programName);
        long institutionId = session.api().getPublic("/institutions").get(0).get("id").asLong();
        for (Situation situation : situations()) {
            seedSituation(situation, programId, planId, institutionId);
        }
    }

    private void seedSituation(Situation situation, long programId, long planId, long institutionId) {
        String username = usernameOf(situation.number());
        long studentId = findOrRegisterStudent(username, situation.number(), institutionId);
        if (hasEnrollment(studentId, programId)) {
            return;
        }
        int entryYear = ApplicationTime.today().getYear() - (situation.outOfTerm() ? OUT_OF_TERM_YEARS_BACK : IN_TERM_YEARS_BACK);
        long enrollmentId = insertEnrollment(studentId, programId, planId, "ENROLLED", entryYear);
        situation.courses().forEach((subjectName, status) ->
                insertCourse(studentId, enrollmentId, programId, subjectName, status));
        if (situation.graduationRequestOpen()) {
            insertOpenGraduationRequest(enrollmentId);
        }
        if (situation.hasWithdrawnEnrollment()) {
            insertWithdrawnEnrollment(studentId, programId, planId, entryYear + 1);
        }
    }

    private long programIdOf(String programName) {
        Long programId = session.findIdByName(session.api().get(DemoPersona.ADMIN, "/programs"), programName);
        if (programId == null) {
            throw new IllegalStateException("No existe la carrera " + programName);
        }
        return programId;
    }

    private long findOrRegisterStudent(String username, int number, long institutionId) {
        Long existing = DemoPeopleSeedStep.findStudentId(session, username);
        if (existing == null) {
            Map<String, Object> request = new LinkedHashMap<>();
            request.put("nombre", "Alumno");
            request.put("apellido", "Pase " + String.format("%02d", number));
            request.put("email", username + "@demo.local");
            request.put("username", username);
            request.put("password", DemoPersona.PASSWORD);
            request.put("institutionId", institutionId);
            request.put("acceptedTerms", true);
            request.put("acceptedPrivacy", true);
            request.put("acceptedInstitutionalNotices", true);
            request.put("birthDate", "2000-01-15");
            session.api().register(request);
        }
        identityCompleter.completeIfMissing(username, String.valueOf(FIRST_STUDENT_DNI + number));
        session.studentIdsByUsername().remove(username);
        return DemoPeopleSeedStep.findStudentId(session, username);
    }

    private boolean hasEnrollment(long studentId, long programId) {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from program_enrollment where student_id = ? and program_id = ?", Integer.class,
                studentId, programId);
        return count != null && count > 0;
    }

    private long insertEnrollment(long studentId, long programId, long planId, String status, int entryYear) {
        return jdbcTemplate.queryForObject("""
                insert into program_enrollment (student_id, program_id, plan_id, status, enrollment_date, entry_year)
                values (?, ?, ?, ?, ?, ?) returning id
                """, Long.class, studentId, programId, planId, status, LocalDate.of(entryYear, 3, 1).atStartOfDay(),
                entryYear);
    }

    private void insertWithdrawnEnrollment(long studentId, long programId, long planId, int entryYear) {
        jdbcTemplate.update("""
                insert into program_enrollment (student_id, program_id, plan_id, status, enrollment_date, entry_year,
                    withdrawal_effective_date)
                values (?, ?, ?, 'WITHDRAWN', ?, ?, ?)
                """, studentId, programId, planId, LocalDate.of(entryYear, 3, 1).atStartOfDay(), entryYear,
                ApplicationTime.today().minusMonths(1));
    }

    private void insertCourse(long studentId, long enrollmentId, long programId, String subjectName, CourseStatus status) {
        long sectionId = sectionIdOf(subjectName, programId);
        boolean graded = status == CourseStatus.APPROVED;
        Integer attemptNumber = status == CourseStatus.FAILED ? 1 : null;
        jdbcTemplate.update("""
                insert into subject_section_enrollment (student_id, program_enrollment_id, program_section_id, status,
                    enrolled_at, attempt_number, final_score, final_grade_type, final_score_date)
                values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, studentId, enrollmentId, sectionId, status.name(), ApplicationTime.today().minusMonths(6).atStartOfDay(),
                attemptNumber, graded ? FINAL_PASSING_SCORE : null, graded ? "FINAL_EXAM" : null,
                graded ? ApplicationTime.today().minusMonths(2) : null);
    }

    private long sectionIdOf(String subjectName, long programId) {
        return jdbcTemplate.queryForObject("""
                select ss.id from subject_section ss
                join subject s on s.id = ss.subject_id
                join academic_offering_cycle c on c.id = ss.academic_offering_cycle_id
                where s.name = ? and c.program_id = ? order by ss.id limit 1
                """, Long.class, subjectName, programId);
    }

    private void insertOpenGraduationRequest(long enrollmentId) {
        jdbcTemplate.update("insert into graduation_request (program_enrollment_id, status, requested_at) values (?, 'REQUESTED', ?)",
                enrollmentId, ApplicationTime.today().minusDays(3).atStartOfDay());
    }

    private static Map<String, CourseStatus> approved(List<String> subjects) {
        Map<String, CourseStatus> courses = new LinkedHashMap<>();
        subjects.forEach(subject -> courses.put(subject, CourseStatus.APPROVED));
        return courses;
    }

    private static Map<String, CourseStatus> approved(List<String> firstGroup, List<String> secondGroup) {
        Map<String, CourseStatus> courses = approved(firstGroup);
        courses.putAll(approved(secondGroup));
        return courses;
    }

    private static Map<String, CourseStatus> withCourse(String subject, CourseStatus status) {
        Map<String, CourseStatus> courses = approved(List.of(FIRST_YEAR_PEDAGOGY));
        courses.put(subject, status);
        return courses;
    }

    private static Map<String, CourseStatus> allApprovedExceptRegularFinal() {
        Map<String, CourseStatus> courses = approved(ALL_SUBJECTS);
        courses.put(EDUCATIONAL_RESEARCH, CourseStatus.REGULAR);
        return courses;
    }
}
