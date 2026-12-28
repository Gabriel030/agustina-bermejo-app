package com.red_escuela.backend.reports.controller;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditLogEntry;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.AcademicReproductionFixtures;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentRosterReportsHttpIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private AuditLogRepository auditLogRepository;

    private AcademicReproductionFixtures fixtures;
    private Program program;
    private SubjectSection section;
    private Long planId;
    private String director;
    private String teacher;

    @BeforeEach
    void setUp() {
        fixtures = new AcademicReproductionFixtures(entityManager);
        program = fixtures.program("Teología");
        Subject subject = fixtures.subject("Álgebra");
        fixtures.programSubject(program, subject, 1, CurricularTerm.FIRST);
        section = fixtures.section(subject, fixtures.openTerm(), fixtures.scheme(1, 0, true));
        entityManager.flush();
        planId = TestCurriculumPlans.planOf(program).getId();
        director = tokenFor("DIRECTOR", 1);
        teacher = tokenFor("DOCENTE", 2);
    }

    private String tokenFor(String roleName, int index) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Reportes");
        person.setLastname(roleName);
        person.setUsername("roster.reports." + roleName.toLowerCase());
        person.setDni(String.valueOf(93_000_000 + index));
        person.setEmail("roster.reports." + roleName.toLowerCase() + "@example.com");
        person.setPassword("not-used");
        person.setAuthProvider(AuthProvider.LOCAL);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }

    private ProgramEnrollment enrolled(String dni, ProgramEnrollmentStatus status, EnrollmentStatus sectionStatus) {
        ProgramEnrollment enrollment = fixtures.programEnrollment(fixtures.student(dni), program, status);
        if (sectionStatus != null) {
            fixtures.sectionEnrollment(enrollment.getStudent(), enrollment, section, sectionStatus);
        }
        entityManager.flush();
        return enrollment;
    }

    private ResultActions call(String path, String token, String... params) throws Exception {
        MockHttpServletRequestBuilder request = get(path).header("Authorization", "Bearer " + token).param("planId", String.valueOf(planId));
        for (int index = 0; index + 1 < params.length; index += 2) {
            request = request.param(params[index], params[index + 1]);
        }
        return mockMvc.perform(request);
    }

    private List<AuditLogEntry> auditOf(AuditEntityType type) {
        return auditLogRepository.findAll().stream().filter(entry -> entry.getEntityType() == type).toList();
    }

    @Test
    void rosterWithoutPermissionIsForbidden() throws Exception {
        call("/reports/student-roster", teacher).andExpect(status().isForbidden());
        call("/reports/student-roster/export", teacher, "format", "xlsx").andExpect(status().isForbidden());
    }

    @Test
    void regularNotAttendingWithoutPermissionIsForbidden() throws Exception {
        call("/reports/regular-not-attending", teacher).andExpect(status().isForbidden());
        call("/reports/regular-not-attending/export", teacher, "format", "xlsx").andExpect(status().isForbidden());
    }

    @Test
    void rosterWithRegularConditionHasTheSameCountAsTheStatusMatrix() throws Exception {
        enrolled("71000001", ProgramEnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS);
        enrolled("71000002", ProgramEnrollmentStatus.ENROLLED, EnrollmentStatus.APPROVED);
        enrolled("71000003", ProgramEnrollmentStatus.ENROLLED, null);

        call("/reports/status-matrix", director).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(3));
        call("/reports/student-roster", director, "condition", "REGULAR")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void rosterDefaultsToRegularAndReportsActiveSubjectCount() throws Exception {
        enrolled("71000001", ProgramEnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS);
        enrolled("71000002", ProgramEnrollmentStatus.PAUSED, null);

        call("/reports/student-roster", director)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].documentNumber").value("71000001"))
                .andExpect(jsonPath("$.items[0].condition").value("REGULAR"))
                .andExpect(jsonPath("$.items[0].activeSubjectCount").value(1));
    }

    @Test
    void rosterWithAllConditionIncludesPausedStudentsAsNotRegular() throws Exception {
        enrolled("71000001", ProgramEnrollmentStatus.ENROLLED, null);
        enrolled("71000002", ProgramEnrollmentStatus.PAUSED, null);

        call("/reports/student-roster", director, "condition", "ALL")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[1].condition").value("NOT_REGULAR"));
        call("/reports/student-roster", director, "condition", "NOT_REGULAR")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].documentNumber").value("71000002"));
    }

    @Test
    void rosterSearchFiltersByDocumentNumber() throws Exception {
        enrolled("71000001", ProgramEnrollmentStatus.ENROLLED, null);
        enrolled("71000002", ProgramEnrollmentStatus.ENROLLED, null);

        call("/reports/student-roster", director, "q", "71000002")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].documentNumber").value("71000002"));
    }

    @Test
    void regularNotAttendingExcludesStudentsWithAnActiveSectionAndPausedOnes() throws Exception {
        enrolled("71000001", ProgramEnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS);
        enrolled("71000002", ProgramEnrollmentStatus.ENROLLED, EnrollmentStatus.APPROVED);
        enrolled("71000003", ProgramEnrollmentStatus.PAUSED, null);

        call("/reports/regular-not-attending", director)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].documentNumber").value("71000002"));
    }

    @Test
    void rosterExportIsAuditedAndNamedAfterTheReport() throws Exception {
        enrolled("71000001", ProgramEnrollmentStatus.ENROLLED, null);

        call("/reports/student-roster/export", director, "format", "xlsx")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("nomina-de-alumnos-")));

        assertThat(auditOf(AuditEntityType.STUDENT_ROSTER_LISTING)).hasSize(1);
    }

    @Test
    void regularNotAttendingExportIsAudited() throws Exception {
        enrolled("71000001", ProgramEnrollmentStatus.ENROLLED, null);

        call("/reports/regular-not-attending/export", director, "format", "pdf")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("alumnos-regulares-sin-cursar-")));

        assertThat(auditOf(AuditEntityType.REGULAR_NOT_ATTENDING_LISTING)).hasSize(1);
    }

    @Test
    void catalogMarksBothReportsAsAvailable() throws Exception {
        mockMvc.perform(get("/reports/catalog").header("Authorization", "Bearer " + director))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[*].reports[?(@.type=='STUDENT_ROSTER')].available").value(true))
                .andExpect(jsonPath("$.categories[*].reports[?(@.type=='REGULAR_STUDENTS_NOT_ATTENDING')].available").value(true));
    }
}
