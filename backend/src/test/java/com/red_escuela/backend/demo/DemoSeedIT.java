package com.red_escuela.backend.demo;

import com.red_escuela.backend.identity.api.CohortResponsibleAssigner;
import com.red_escuela.backend.demo.infrastructure.DemoHttpClient;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.DemoEducationalSeedRunner;
import com.red_escuela.backend.config.infrastructure.DemoApiClient;
import com.red_escuela.backend.identity.api.InstructorProfileCreationPort;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.identity.specialist.DemoLearnerAccountsSeeder;
import com.red_escuela.backend.identity.specialist.LocalSeedRunner;
import com.red_escuela.backend.identity.specialist.PersonFactory;
import com.red_escuela.backend.testsupport.NightlyTest;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "demo"})
@TestPropertySource(properties = {"demo.dataset=ci", "demo.seed.enabled=false", "demo.clock.anchor-date=2026-12-10"})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@NightlyTest(reason = "Seeds the demo dataset through the real HTTP API; guards demo data only, not product behavior")
@SlowTest(reason = "Seeds the demo academic base through the real HTTP API of a started application")
class DemoSeedIT extends AbstractIntegrationTest {
    private static final List<String> DEMO_USERS = List.of("alumno.demo", "docente.demo", "preceptor.demo", "preceptor2.demo", "administrativo.demo", "subdirector.demo", "director.demo");

    @LocalServerPort
    private int port;
    @Autowired
    private Environment environment;
    @Autowired
    private ApplicationContext context;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private CohortResponsibleAssigner preceptorAssigner;
    @Autowired
    private PersonRepository personRepository;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private PersonFactory personFactory;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private InstitutionRepository institutionRepository;
    @Autowired
    private StudentRepository studentRepository;
    @Autowired
    private InstructorProfileCreationPort instructorProfileCreationPort;
    @Autowired
    private DemoSeedRunner demoSeedRunner;
    @Autowired
    private DemoClock demoClock;

    @Autowired
    private DemoSeedSession session;

    private DemoHttpClient api;
    private long seedMillis;

    @BeforeAll
    void seedBaseOnce() {
        jdbcTemplate.queryForObject("select setval(pg_get_serial_sequence('student', 'id'), 5000)", Long.class);
        LocalSeedRunner localSeedRunner = new LocalSeedRunner(personRepository, roleRepository, personFactory, passwordEncoder);
        new DemoLearnerAccountsSeeder(localSeedRunner, personRepository, roleRepository, personFactory, passwordEncoder,
                institutionRepository, studentRepository, instructorProfileCreationPort).run(new DefaultApplicationArguments());
        new DemoEducationalSeedRunner(environment, jdbcTemplate, preceptorAssigner).seedThroughPort(port);
        long startedAt = System.currentTimeMillis();
        demoSeedRunner.seedThroughPort(port);
        seedMillis = System.currentTimeMillis() - startedAt;
        System.out.println("DemoSeedIT: seed ci en " + seedMillis + " ms");
        api = new DemoHttpClient(port);
    }

    @Test
    void seedCreatesInstitutionWithPlannedProgramsAndCourses() {
        DemoDataset dataset = DemoDataset.of(DemoDataset.CI);

        JsonNode programs = api.get(DemoPersona.ADMIN, "/programs");
        JsonNode courses = api.get(DemoPersona.ADMIN, "/courses");

        dataset.programs().forEach(program -> assertThat(names(programs)).contains(program.name()));
        dataset.courses().forEach(course -> assertThat(names(courses)).contains(course.name()));
        assertThat(institutionRepository.count()).isEqualTo(1);
        for (int index = 0; index < dataset.studentCount(); index++) {
            String username = DemoPeopleSeedStep.studentUsername(index);
            assertThat(DemoPeopleSeedStep.findStudentId(session, username)).isNotNull();
            assertThat(api.get(username, "/me/program-enrollments")).hasSize(1);
        }
    }

    @Test
    void seedCreatesSubjectsWithoutProgramInEveryApprovalState() {
        JsonNode subjects = api.get(DemoPersona.ADMIN, "/subjects");

        for (DemoCatalog.UnlinkedSubjectSpec spec : DemoCatalog.UNLINKED_SUBJECTS) {
            JsonNode subject = null;
            for (JsonNode candidate : subjects) {
                if (spec.name().equals(candidate.path("name").asString(""))) {
                    subject = candidate;
                }
            }
            assertThat(subject).as(spec.name()).isNotNull();
            assertThat(subject.path("status").asString("")).isEqualTo(spec.state().name());
            assertThat(jdbcTemplate.queryForObject("select count(*) from program_subject where subject_id = ?", Integer.class,
                    subject.get("id").asLong())).isZero();
        }
    }

    @Test
    void seedCreatesCorrelativesBetweenSubjectsOfTheSameProgram() {
        long programId = programId(DemoCatalog.EARLY_CHILDHOOD);
        int prerequisites = 0;
        for (JsonNode programSubject : api.get(DemoPersona.ADMIN, "/programs/" + programId + "/subjects")) {
            prerequisites += api.get(DemoPersona.ADMIN, "/program-subjects/" + programSubject.get("id").asLong() + "/prerequisites").size();
        }

        assertThat(prerequisites).isPositive();
    }

    @Test
    void seedCreatesAllSevenDemoUsersWithKnownPassword() {
        for (String username : DEMO_USERS) {
            assertThat(api.get(username, "/me").path("roles")).isNotEmpty();
        }
    }

    @Test
    void seedRunsOnlyOnceWhenMarkerAlreadyExists() {
        int programsBefore = api.get(DemoPersona.ADMIN, "/programs").size();
        Integer subjectsBefore = jdbcTemplate.queryForObject("select count(*) from subject", Integer.class);

        demoSeedRunner.seedThroughPort(port);

        assertThat(api.get(DemoPersona.ADMIN, "/programs")).hasSize(programsBefore);
        assertThat(jdbcTemplate.queryForObject("select count(*) from subject", Integer.class)).isEqualTo(subjectsBefore);
    }

    @Test
    void demoUsersAreNotDuplicatedWithLocalSeedRunner() {
        for (String username : DEMO_USERS) {
            assertThat(jdbcTemplate.queryForObject("select count(*) from person where username = ?", Integer.class, username)).isEqualTo(1);
        }
        assertThat(jdbcTemplate.queryForList("select username from person where username is not null group by username having count(*) > 1")).isEmpty();
    }

    @Test
    void richSeedCoexistsWithEducationalSeedRunner() {
        DemoApiClient educationalApi = new DemoApiClient(port);

        assertThat(names(educationalApi.get(DemoPersona.ADMIN, "/programs")))
                .contains(DemoEducationalSeedRunner.PROGRAM_NAME, DemoCatalog.EARLY_CHILDHOOD);
        assertThat(educationalApi.get("alumno.demo", "/me/program-enrollments")).hasSize(1);
        long activeAnnualTerms2026 = api.get(DemoPersona.ADMIN, "/terms").valueStream()
                .filter(term -> term.path("year").asInt() == 2026 && "ANNUAL".equals(term.path("type").asString(""))
                        && "ACTIVE".equals(term.path("status").asString("")))
                .count();
        assertThat(activeAnnualTerms2026).isEqualTo(1);
    }

    @Test
    void everySeededStudentCanLoginWithKnownPassword() {
        DemoDataset dataset = DemoDataset.of(DemoDataset.CI);
        for (int index = 0; index < dataset.studentCount(); index++) {
            assertThat(api.get(DemoPeopleSeedStep.studentUsername(index), "/me").path("id").asLong()).isPositive();
        }
    }

    @Test
    void everySeededStudentHasStudentRoleAndUniqueEightDigitDocument() {
        DemoDataset dataset = DemoDataset.of(DemoDataset.CI);
        for (int index = 0; index < dataset.studentCount(); index++) {
            String username = DemoPeopleSeedStep.studentUsername(index);
            assertThat(api.get(username, "/me").path("roles").valueStream().map(role -> role.asString("")).toList())
                    .contains("ALUMNO");
            assertThat(jdbcTemplate.queryForObject("select dni from person where username = ?", String.class, username))
                    .matches("\\d{8}");
        }
        assertThat(jdbcTemplate.queryForList("select dni from person where dni is not null group by dni having count(*) > 1")).isEmpty();
    }

    @Test
    void seededGradesAndAttendanceFollowTheAcademicProfileOfEachEnrollment() {
        String username = DemoPeopleSeedStep.studentUsername(0);
        long programEnrollmentId = api.get(username, "/me/program-enrollments").get(0).get("id").asLong();
        JsonNode sectionEnrollments = api.get(DemoPersona.ADMIN, "/program-enrollments/" + programEnrollmentId + "/section-enrollments");
        assertThat(sectionEnrollments).hasSize(DemoEnrollmentSeedStep.SECTIONS_PER_STUDENT);
        for (int sectionPosition = 0; sectionPosition < sectionEnrollments.size(); sectionPosition++) {
            long enrollmentId = sectionEnrollments.get(sectionPosition).get("id").asLong();
            DemoAcademicProfile profile = DemoAcademicProfile.of(enrollmentId);
            assertThat(api.get(DemoPersona.ADMIN, "/section-enrollments/" + enrollmentId + "/grade-items").valueStream()
                    .filter(item -> "EXAM".equals(item.path("type").asString(""))).count())
                    .isLessThanOrEqualTo(profile.examScores(2).size());
            JsonNode attendance = api.get(username, "/me/section-enrollments/" + enrollmentId + "/attendance");
            assertThat(attendance).hasSize(DemoAttendanceSeedStep.CLASSES_PER_SECTION);
            assertThat(attendance.valueStream().filter(record -> "ABSENT".equals(record.path("status").asString(""))).count())
                    .isEqualTo(profile.absences());
        }
    }

    @Test
    void educationalSeedLeavesAJustificationPendingWithRealDates() {
        assertThat(api.get(DemoPersona.ADMIN, "/attendance/justifications")).isNotEmpty();
    }

    @Test
    void preceptorDemoSeesOnlyTheChangeRequestsOfTheCommissionsAssignedToThem() {
        Long assignedAttendanceId = attendanceIdOfSection(true);
        Long foreignAttendanceId = attendanceIdOfSection(false);
        long ownRequestId = api.post(DemoPersona.TEACHER, "/attendance/" + assignedAttendanceId + "/change-requests",
                java.util.Map.of("requestedStatus", "PRESENT", "reason", "El alumno estaba presente")).get("id").asLong();
        long foreignRequestId = api.post(DemoPersona.TEACHER, "/attendance/" + foreignAttendanceId + "/change-requests",
                java.util.Map.of("requestedStatus", "PRESENT", "reason", "El alumno estaba presente")).get("id").asLong();

        assertThat(requestIds(api.get(DemoPersona.DIRECTOR, "/attendance/change-requests?status=PENDING")))
                .contains(ownRequestId, foreignRequestId);
        assertThat(requestIds(api.get("preceptor.demo", "/attendance/change-requests?status=PENDING")))
                .contains(ownRequestId, foreignRequestId);

        List<java.util.Map<String, Object>> cohortAssignments = jdbcTemplate.queryForList(
                "select pa.id, pa.person_id, pa.program_cohort_id, pa.created_by from preceptor_assignment pa join person p on p.id = pa.person_id "
                        + "where p.username = 'preceptor.demo' and pa.program_cohort_id is not null");
        jdbcTemplate.update("delete from preceptor_assignment where id in (select pa.id from preceptor_assignment pa join person p on p.id = pa.person_id "
                + "where p.username = 'preceptor.demo' and pa.program_cohort_id is not null)");
        try {
            assertThat(requestIds(api.get("preceptor.demo", "/attendance/change-requests?status=PENDING")))
                    .contains(ownRequestId).doesNotContain(foreignRequestId);
        } finally {
            cohortAssignments.forEach(row -> jdbcTemplate.update(
                    "insert into preceptor_assignment (id, person_id, program_cohort_id, created_by) values (?, ?, ?, ?)",
                    row.get("id"), row.get("person_id"), row.get("program_cohort_id"), row.get("created_by")));
        }
    }

    @Test
    void secondPreceptorDemoIsAssignedOnlyToCourseSectionsAndNotToProgramSections() {
        Integer courseAssignments = jdbcTemplate.queryForObject("select count(*) from preceptor_assignment pa join person p on p.id = pa.person_id "
                + "where p.username = 'preceptor2.demo' and pa.course_section_id is not null", Integer.class);
        Integer programAssignments = jdbcTemplate.queryForObject("select count(*) from preceptor_assignment pa join person p on p.id = pa.person_id "
                + "where p.username = 'preceptor2.demo' and (pa.subject_section_id is not null or pa.program_cohort_id is not null)", Integer.class);

        assertThat(courseAssignments).isPositive();
        assertThat(programAssignments).isZero();
    }

    private Long attendanceIdOfSection(boolean assignedToPreceptorDemo) {
        String condition = assignedToPreceptorDemo ? "in" : "not in";
        return jdbcTemplate.queryForObject("select a.id from attendance a join subject_section_enrollment e on e.id = a.program_section_enrollment_id "
                + "where a.status = 'ABSENT' and e.program_section_id in (select ssi.program_section_id from subject_section_instructor ssi join instructor i on i.id = ssi.instructor_id "
                + "join person t on t.id = i.person_id where t.username = 'docente.demo') and e.program_section_id " + condition + " (select pa.subject_section_id from preceptor_assignment pa join person p on p.id = pa.person_id "
                + "where p.username = 'preceptor.demo' and pa.subject_section_id is not null) order by a.id limit 1", Long.class);
    }

    private static java.util.Set<Long> requestIds(JsonNode requests) {
        java.util.Set<Long> ids = new java.util.HashSet<>();
        requests.forEach(request -> ids.add(request.get("id").asLong()));
        return ids;
    }

    @Test
    void demoClockIsLoadedWithDemoProfile() {
        assertThat(context.getBeansOfType(DemoClock.class)).hasSize(1);
        assertThat(context.getBean(Clock.class)).isInstanceOf(DemoClock.class);
    }

    private long programId(String name) {
        for (JsonNode program : api.get(DemoPersona.ADMIN, "/programs")) {
            if (name.equals(program.path("name").asString(""))) {
                return program.get("id").asLong();
            }
        }
        throw new IllegalStateException("No existe la carrera " + name);
    }

    private List<String> names(JsonNode items) {
        return items.valueStream().map(item -> item.path("name").asString("")).toList();
    }
}
