package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplicationStatus;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import jakarta.persistence.EntityManager;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EnrollmentListingExportIT extends AbstractIntegrationTest {

    private static final String MARKER = "Zzinscripcion";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PermissionSnapshotCache permissionSnapshotCache;

    private Institution institution;
    private Program program;

    private String tokenWithRole(String username, String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername(username);
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private Student persistStudent(String lastname, String name, String dni, StudentOnboardingStatus onboarding) {
        if (institution == null) {
            institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
        }
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName(name);
        person.setLastname(lastname);
        person.setDni(dni);
        person.setUsername("usuario." + lastname.toLowerCase());
        person.setEmail("persona." + lastname.toLowerCase() + "@example.com");
        person.setPhoneNumber("341-5559999");
        person.setAuthProvider(AuthProvider.LOCAL);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(onboarding);
        student.setRegisteredAt(LocalDateTime.of(2026, 11, 20, 10, 0));
        entityManager.persist(student);
        entityManager.flush();
        return student;
    }

    private void persistApplication(Student student, ProgramEnrollmentApplicationStatus status) {
        if (program == null) {
            program = new Program();
            program.setVisibleInCatalog(true);
            program.setName("Diseño Gráfico");
            program.setTotalYears(3);
            program.setTotalCreditsRequired(0);
            entityManager.persist(program);
        }
        ProgramEnrollmentApplication application = new ProgramEnrollmentApplication();
        application.setStudent(student);
        application.setProgram(program);
        application.setStatus(status);
        application.setRequestedAt(LocalDateTime.of(2026, 12, 1, 9, 0));
        entityManager.persist(application);
        entityManager.flush();
    }

    private Sheet sheetOf(MvcResult result) throws Exception {
        return new XSSFWorkbook(new ByteArrayInputStream(result.getResponse().getContentAsByteArray())).getSheetAt(0);
    }

    private List<String> headersOf(Sheet sheet) {
        List<String> headers = new ArrayList<>();
        sheet.getRow(0).forEach(cell -> headers.add(cell.getStringCellValue()));
        return headers;
    }

    private String allText(Sheet sheet) {
        StringBuilder text = new StringBuilder();
        sheet.forEach(row -> row.forEach(cell -> text.append(cell.getStringCellValue()).append('|')));
        return text.toString();
    }

    @Test
    void administrativeExportsProspectsWithoutThePhoneColumn() throws Exception {
        persistStudent(MARKER + "A", "Ana", "33111001", StudentOnboardingStatus.PROSPECTO);
        persistStudent(MARKER + "B", "Luis", "33111002", StudentOnboardingStatus.PROSPECTO);
        persistStudent("Ajeno", "Persona", "33111003", StudentOnboardingStatus.PROSPECTO);
        String token = tokenWithRole("administrativo.prospectos", "ADMINISTRATIVO");

        Sheet sheet = sheetOf(mockMvc.perform(get("/prospects/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(sheet.getLastRowNum()).isEqualTo(2);
        assertThat(headersOf(sheet)).doesNotContain("Teléfono");
        assertThat(allText(sheet)).doesNotContain("341-5559999");
    }

    @Test
    void directorExportsProspectsWithThePhoneColumn() throws Exception {
        persistStudent(MARKER + "C", "Ana", "33222001", StudentOnboardingStatus.PROSPECTO);
        String token = tokenWithRole("director.prospectos", "DIRECTOR");

        Sheet sheet = sheetOf(mockMvc.perform(get("/prospects/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(headersOf(sheet)).contains("Teléfono");
        assertThat(allText(sheet)).contains("341-5559999");
    }

    @Test
    void preceptorCanSeeProspectsButCannotExportThem() throws Exception {
        String token = tokenWithRole("preceptor.prospectos", "PRECEPTOR");

        mockMvc.perform(get("/prospects").header("Authorization", token)).andExpect(status().isOk());
        mockMvc.perform(get("/prospects/export").param("format", "xlsx").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void prospectNamesStartingWithAFormulaTriggerAreExportedAsText() throws Exception {
        persistStudent(MARKER + "D", "=cmd|' /C calc'!A0", "33333001", StudentOnboardingStatus.PROSPECTO);
        String token = tokenWithRole("administrativo.formula.prospectos", "ADMINISTRATIVO");

        Sheet sheet = sheetOf(mockMvc.perform(get("/prospects/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(allText(sheet)).contains("'=cmd|' /C calc'!A0");
    }

    @Test
    void emptyProspectListingIsReportedAndNoFileIsGenerated() throws Exception {
        String token = tokenWithRole("administrativo.vacio.prospectos", "ADMINISTRATIVO");

        mockMvc.perform(get("/prospects/export").param("search", "nadie-" + MARKER).param("format", "pdf")
                        .header("Authorization", token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTHING_TO_EXPORT"));
    }

    @Test
    void prospectDownloadIsAudited() throws Exception {
        persistStudent(MARKER + "E", "Ana", "33444001", StudentOnboardingStatus.PROSPECTO);
        String token = tokenWithRole("administrativo.auditoria.prospectos", "ADMINISTRATIVO");

        mockMvc.perform(get("/prospects/export").param("search", MARKER).param("format", "pdf").header("Authorization", token))
                .andExpect(status().isOk());

        var entry = jdbc.queryForMap("select entity_type, after_value, reason from audit_log where action = 'LISTING_EXPORTED' order by id desc limit 1");
        assertThat(entry.get("entity_type")).isEqualTo("PROSPECT_LISTING");
        assertThat(entry.get("after_value")).isEqualTo("filas=1; formato=pdf; datos personales=no");
        assertThat(entry.get("reason")).isEqualTo("búsqueda=" + MARKER);
    }

    @Test
    void resolvedApplicationsExportHonoursTheStatusFilterAndHidesTheDniFromAdministrative() throws Exception {
        persistApplication(persistStudent(MARKER + "F", "Ana", "34111001", StudentOnboardingStatus.CONFIRMADO), ProgramEnrollmentApplicationStatus.REJECTED);
        persistApplication(persistStudent(MARKER + "G", "Luis", "34111002", StudentOnboardingStatus.CONFIRMADO), ProgramEnrollmentApplicationStatus.APPROVED);
        String token = tokenWithRole("administrativo.solicitudes", "ADMINISTRATIVO");

        mockMvc.perform(get("/program-enrollment-applications/history").param("search", MARKER).param("status", "REJECTED")
                        .header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(1));
        Sheet sheet = sheetOf(mockMvc.perform(get("/program-enrollment-applications/export").param("search", MARKER)
                        .param("status", "REJECTED").param("format", "xlsx").header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(sheet.getLastRowNum()).isEqualTo(1);
        assertThat(allText(sheet)).contains(MARKER + "F").contains("Rechazada").doesNotContain(MARKER + "G");
        assertThat(headersOf(sheet)).doesNotContain("DNI");
        assertThat(allText(sheet)).doesNotContain("34111001");
    }

    @Test
    void directorExportsApplicationsWithTheDniColumn() throws Exception {
        persistApplication(persistStudent(MARKER + "H", "Ana", "34222001", StudentOnboardingStatus.CONFIRMADO), ProgramEnrollmentApplicationStatus.APPROVED);
        String token = tokenWithRole("director.solicitudes", "DIRECTOR");

        Sheet sheet = sheetOf(mockMvc.perform(get("/program-enrollment-applications/export").param("search", MARKER)
                        .param("format", "xlsx").header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(headersOf(sheet)).contains("DNI");
        assertThat(allText(sheet)).contains("34222001");
    }

    @Test
    void pendingApplicationsCanBeExportedAsTheirOwnListing() throws Exception {
        persistApplication(persistStudent(MARKER + "I", "Ana", "34333001", StudentOnboardingStatus.CONFIRMADO), ProgramEnrollmentApplicationStatus.PENDING);
        String token = tokenWithRole("administrativo.pendientes", "ADMINISTRATIVO");

        MvcResult result = mockMvc.perform(get("/program-enrollment-applications/export").param("pending", "true")
                        .param("format", "xlsx").header("Authorization", token))
                .andExpect(status().isOk()).andReturn();

        assertThat(allText(sheetOf(result))).contains(MARKER + "I").contains("Pendiente");
        var entry = jdbc.queryForMap("select entity_type, reason from audit_log where action = 'LISTING_EXPORTED' order by id desc limit 1");
        assertThat(entry.get("entity_type")).isEqualTo("PROGRAM_APPLICATION_LISTING");
        assertThat((String) entry.get("reason")).startsWith("listado=pendientes");
    }

    @Test
    void preceptorCanReviewApplicationsButCannotExportThem() throws Exception {
        String token = tokenWithRole("preceptor.solicitudes", "PRECEPTOR");

        mockMvc.perform(get("/program-enrollment-applications/pending").header("Authorization", token)).andExpect(status().isOk());
        mockMvc.perform(get("/program-enrollment-applications/export").param("pending", "true").param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void aRoleThatCannotSeeApplicationsCannotExportThemEvenIfItHoldsTheExportPermission() throws Exception {
        String token = tokenWithRole("administrativo.sin.lectura", "ADMINISTRATIVO");
        try {
            jdbc.update("delete from role_permission where role = 'ADMINISTRATIVO' and permission_id = (select id from permission where code = 'enrollment.read_program_applications')");
            permissionSnapshotCache.invalidate();

            mockMvc.perform(get("/program-enrollment-applications/pending").header("Authorization", token)).andExpect(status().isForbidden());
            mockMvc.perform(get("/program-enrollment-applications/export").param("pending", "true").param("format", "xlsx")
                            .header("Authorization", token))
                    .andExpect(status().isForbidden());
        } finally {
            jdbc.update("insert into role_permission (role, permission_id) select 'ADMINISTRATIVO', id from permission where code = 'enrollment.read_program_applications'");
            permissionSnapshotCache.invalidate();
        }
    }

    @Test
    void emptyApplicationListingIsReportedAndNoFileIsGenerated() throws Exception {
        String token = tokenWithRole("administrativo.vacio.solicitudes", "ADMINISTRATIVO");

        mockMvc.perform(get("/program-enrollment-applications/export").param("search", "nadie-" + MARKER).param("format", "pdf")
                        .header("Authorization", token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTHING_TO_EXPORT"));
    }
}
