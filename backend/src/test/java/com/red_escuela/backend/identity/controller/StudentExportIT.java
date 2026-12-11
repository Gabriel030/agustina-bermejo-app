package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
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
import java.time.LocalDate;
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
class StudentExportIT extends AbstractIntegrationTest {

    private static final String MARKER = "Zzexport";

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

    private Institution institution;

    private Institution institution() {
        if (institution == null) {
            institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
        }
        return institution;
    }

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
        Address address = new Address();
        address.setStreet("Calle Falsa");
        address.setNumber("123");
        address.setCity("Rosario");
        entityManager.persist(address);
        Person person = new Person();
        person.setName(name);
        person.setLastname(lastname);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail("alumno." + lastname.toLowerCase() + "@example.com");
        person.setPhoneNumber("341-5550000");
        person.setBirthDate(LocalDate.of(2000, 3, 15));
        person.setAuthProvider(AuthProvider.LOCAL);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        if (onboarding == StudentOnboardingStatus.CONFIRMADO) {
            person.getRoles().add(roleRepository.findByName("ALUMNO").orElseThrow());
        }
        entityManager.persist(person);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution());
        student.setOnboardingStatus(onboarding);
        entityManager.persist(student);
        entityManager.flush();
        return student;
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
    void administrativeExportsTheFilteredListingWithoutPersonalDataColumns() throws Exception {
        persistStudent(MARKER + "A", "Ana", "30111001", StudentOnboardingStatus.CONFIRMADO);
        persistStudent(MARKER + "B", "Luis", "30111002", StudentOnboardingStatus.CONFIRMADO);
        persistStudent("Otro", "Persona", "30111003", StudentOnboardingStatus.CONFIRMADO);
        String token = tokenWithRole("administrativo.export", "ADMINISTRATIVO");

        MvcResult result = mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn();

        Sheet sheet = sheetOf(result);
        assertThat(sheet.getLastRowNum()).isEqualTo(2);
        assertThat(headersOf(sheet)).doesNotContain("DNI", "Usuario", "Teléfono", "Fecha de nacimiento", "Domicilio");
        assertThat(allText(sheet)).doesNotContain("30111001", "341-5550000", "Calle Falsa", "15/03/2000");
        assertThat(result.getResponse().getHeader("Content-Disposition")).contains("attachment").contains("alumnos-").contains(".xlsx");
    }

    @Test
    void directorExportsPersonalDataColumns() throws Exception {
        persistStudent(MARKER + "C", "Ana", "30222001", StudentOnboardingStatus.CONFIRMADO);
        String token = tokenWithRole("director.export", "DIRECTOR");

        Sheet sheet = sheetOf(mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(headersOf(sheet)).contains("DNI", "Usuario", "Teléfono", "Fecha de nacimiento", "Domicilio");
        assertThat(allText(sheet)).contains("30222001", "341-5550000", "15/03/2000", "Calle Falsa 123, Rosario");
    }

    @Test
    void deputyDirectorInheritsAdministrativeAccessWithoutPersonalData() throws Exception {
        persistStudent(MARKER + "D", "Ana", "30333001", StudentOnboardingStatus.CONFIRMADO);
        String token = tokenWithRole("subdirector.export", "SUBDIRECTOR");

        Sheet sheet = sheetOf(mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(headersOf(sheet)).doesNotContain("DNI");
    }

    @Test
    void rolesWithoutTheExportPermissionAreRejectedEvenWhenTheyCanSeeTheListing() throws Exception {
        for (String role : List.of("PRECEPTOR", "DOCENTE", "ALUMNO")) {
            mockMvc.perform(get("/students/export").param("format", "xlsx").header("Authorization", tokenWithRole("sin.permiso." + role, role)))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/students/export").param("format", "xlsx")).andExpect(status().isUnauthorized());
    }

    @Test
    void exportingMoreThanOnePageReturnsEveryMatchingRow() throws Exception {
        for (int index = 0; index < 105; index++) {
            persistStudent(MARKER + "P" + String.format("%03d", index), "Ana", "31" + String.format("%06d", index), StudentOnboardingStatus.CONFIRMADO);
        }
        String token = tokenWithRole("administrativo.paginas", "ADMINISTRATIVO");

        mockMvc.perform(get("/students").param("search", MARKER).param("size", "100").header("Authorization", token))
                .andExpect(jsonPath("$.totalElements").value(105));
        Sheet sheet = sheetOf(mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(sheet.getLastRowNum()).isEqualTo(105);
    }

    @Test
    void exportHonoursTheOnboardingFilterOfTheScreen() throws Exception {
        persistStudent(MARKER + "E", "Ana", "30444001", StudentOnboardingStatus.CONFIRMADO);
        persistStudent(MARKER + "F", "Luis", "30444002", StudentOnboardingStatus.PROSPECTO);
        String token = tokenWithRole("administrativo.filtro", "ADMINISTRATIVO");

        Sheet sheet = sheetOf(mockMvc.perform(get("/students/export").param("search", MARKER)
                        .param("onboardingStatus", "PROSPECTO").param("format", "xlsx").header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(sheet.getLastRowNum()).isEqualTo(1);
        assertThat(allText(sheet)).contains(MARKER + "F").doesNotContain(MARKER + "E");
    }

    @Test
    void exportMatchesTheScreenForEveryCohortFilter() throws Exception {
        persistStudent(MARKER + "L", "Ana", "30888001", StudentOnboardingStatus.CONFIRMADO);
        persistStudent(MARKER + "M", "Luis", "30888002", StudentOnboardingStatus.CONFIRMADO);
        String token = tokenWithRole("administrativo.cohorte", "ADMINISTRATIVO");

        for (var filter : List.of(java.util.Map.entry("withoutCohort", "true"), java.util.Map.entry("cohort", "NO-EXISTE-2099"))) {
            String body = mockMvc.perform(get("/students").param("search", MARKER).param(filter.getKey(), filter.getValue())
                            .header("Authorization", token))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            int onScreen = Integer.parseInt(body.replaceAll(".*\"totalElements\":(\\d+).*", "$1"));
            var export = mockMvc.perform(get("/students/export").param("search", MARKER).param(filter.getKey(), filter.getValue())
                    .param("format", "xlsx").header("Authorization", token));
            if (onScreen == 0) {
                export.andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.code").value("NOTHING_TO_EXPORT"));
            } else {
                assertThat(sheetOf(export.andExpect(status().isOk()).andReturn()).getLastRowNum()).isEqualTo(onScreen);
            }
        }
    }

    @Test
    void namesStartingWithAFormulaTriggerAreExportedAsText() throws Exception {
        persistStudent(MARKER + "G", "=HYPERLINK(\"http://x\")", "30555001", StudentOnboardingStatus.CONFIRMADO);
        persistStudent(MARKER + "H", "@SUM(1)", "30555002", StudentOnboardingStatus.CONFIRMADO);
        String token = tokenWithRole("administrativo.formula", "ADMINISTRATIVO");

        Sheet sheet = sheetOf(mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "xlsx")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn());

        assertThat(allText(sheet)).contains("'=HYPERLINK(\"http://x\")", "'@SUM(1)");
    }

    @Test
    void emptyResultIsReportedAndNoFileIsGenerated() throws Exception {
        String token = tokenWithRole("administrativo.vacio", "ADMINISTRATIVO");

        mockMvc.perform(get("/students/export").param("search", "sin-coincidencias-" + MARKER).param("format", "pdf")
                        .header("Authorization", token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("NOTHING_TO_EXPORT"));
    }

    @Test
    void pdfFormatReturnsAPdfFile() throws Exception {
        persistStudent(MARKER + "I", "Ana", "30666001", StudentOnboardingStatus.CONFIRMADO);
        String token = tokenWithRole("administrativo.pdf", "ADMINISTRATIVO");

        MvcResult result = mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "pdf")
                        .header("Authorization", token))
                .andExpect(status().isOk()).andReturn();

        assertThat(result.getResponse().getContentType()).isEqualTo("application/pdf");
        assertThat(new String(result.getResponse().getContentAsByteArray(), 0, 4)).isEqualTo("%PDF");
    }

    @Test
    void unknownFormatIsABadRequest() throws Exception {
        String token = tokenWithRole("administrativo.formato", "ADMINISTRATIVO");

        mockMvc.perform(get("/students/export").param("format", "csv").header("Authorization", token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void eachDownloadIsAuditedWithWhoWhatFiltersAndRowCount() throws Exception {
        persistStudent(MARKER + "J", "Ana", "30777001", StudentOnboardingStatus.CONFIRMADO);
        persistStudent(MARKER + "K", "Luis", "30777002", StudentOnboardingStatus.CONFIRMADO);
        String token = tokenWithRole("director.auditoria", "DIRECTOR");
        Long actorId = jdbc.queryForObject("select id from person where username = 'director.auditoria'", Long.class);

        mockMvc.perform(get("/students/export").param("search", MARKER).param("status", "ACTIVE").param("format", "xlsx")
                .header("Authorization", token)).andExpect(status().isOk());

        var entry = jdbc.queryForMap("select actor_person_id, actor_role, entity_type, after_value, reason from audit_log where action = 'LISTING_EXPORTED' order by id desc limit 1");
        assertThat(entry.get("actor_person_id")).isEqualTo(actorId);
        assertThat(entry.get("actor_role")).isEqualTo("DIRECTOR");
        assertThat(entry.get("entity_type")).isEqualTo("STUDENT_LISTING");
        assertThat(entry.get("after_value")).isEqualTo("filas=2; formato=xlsx; datos personales=sí");
        assertThat(entry.get("reason")).isEqualTo("estado=ACTIVE; búsqueda=" + MARKER);
    }

    @Test
    void aRejectedExportLeavesNoAuditEntry() throws Exception {
        String token = tokenWithRole("administrativo.sinauditoria", "ADMINISTRATIVO");
        Long before = jdbc.queryForObject("select count(*) from audit_log where action = 'LISTING_EXPORTED'", Long.class);

        mockMvc.perform(get("/students/export").param("search", "nadie-" + MARKER).param("format", "xlsx")
                .header("Authorization", token)).andExpect(status().isUnprocessableEntity());

        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'LISTING_EXPORTED'", Long.class)).isEqualTo(before);
    }
}
