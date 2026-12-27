package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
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
import com.red_escuela.backend.shared.time.ApplicationTime;
import jakarta.persistence.EntityManager;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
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
class StudentAdvancedFiltersIT extends AbstractIntegrationTest {

    private static final String MARKER = "Zzfilter";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;

    private Institution institution;
    private String token;

    private Institution institution() {
        if (institution == null) {
            institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
        }
        return institution;
    }

    private String administrativeToken() {
        if (token == null) {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setUsername("administrativo.filtros");
            person.setEmail("administrativo.filtros@example.com");
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            Role role = roleRepository.findByName("ADMINISTRATIVO").orElseThrow();
            person.getRoles().add(role);
            entityManager.persist(person);
            entityManager.flush();
            token = "Bearer " + jwtService.generateAccessToken(person);
        }
        return token;
    }

    private Student persistStudent(String lastname, LocalDate birthDate, String sex) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Ana");
        person.setLastname(MARKER + lastname);
        person.setDni("39" + Math.abs(lastname.hashCode() % 1_000_000));
        person.setUsername(MARKER + lastname);
        person.setEmail(MARKER.toLowerCase() + "." + lastname.toLowerCase() + "@example.com");
        person.setBirthDate(birthDate);
        person.setSex(sex);
        person.setAuthProvider(AuthProvider.LOCAL);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName("ALUMNO").orElseThrow());
        entityManager.persist(person);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution());
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        entityManager.flush();
        return student;
    }

    private Program persistProgram(String name) {
        Program program = new Program();
        program.setName(name);
        program.setTotalYears(3);
        program.setTotalCreditsRequired(100);
        entityManager.persist(program);
        return program;
    }

    private void enroll(Student student, Program program, ProgramEnrollmentStatus status) {
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setStatus(status);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        if (status == ProgramEnrollmentStatus.WITHDRAWN) {
            enrollment.setWithdrawalEffectiveDate(ApplicationTime.today());
            enrollment.setWithdrawalRegisteredOn(ApplicationTime.today());
        }
        entityManager.persist(enrollment);
        entityManager.flush();
    }

    private LocalDate bornYearsAgo(int years, int extraDays) {
        return ApplicationTime.today().minusYears(years).minusDays(extraDays);
    }

    private MockHttpServletRequestBuilder listing(String path) {
        return get(path).param("search", MARKER).header("Authorization", administrativeToken());
    }

    private List<String> listedLastnames(MockHttpServletRequestBuilder request) throws Exception {
        MvcResult result = mockMvc.perform(request.param("size", "100")).andExpect(status().isOk()).andReturn();
        String body = result.getResponse().getContentAsString();
        List<String> lastnames = new ArrayList<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\"apellido\":\"" + MARKER + "([A-Za-z0-9]+)\"").matcher(body);
        while (matcher.find()) {
            lastnames.add(matcher.group(1));
        }
        return lastnames.stream().sorted().toList();
    }

    private List<String> exportedLastnames(MockHttpServletRequestBuilder request) throws Exception {
        MvcResult result = mockMvc.perform(request.param("format", "xlsx")).andExpect(status().isOk()).andReturn();
        Sheet sheet = new XSSFWorkbook(new ByteArrayInputStream(result.getResponse().getContentAsByteArray())).getSheetAt(0);
        List<String> lastnames = new ArrayList<>();
        for (int index = 1; index <= sheet.getLastRowNum(); index++) {
            lastnames.add(sheet.getRow(index).getCell(0).getStringCellValue().substring(MARKER.length()));
        }
        return lastnames.stream().sorted().toList();
    }

    private void givenStudentsByProgramAndStatus() {
        Program nursing = persistProgram(MARKER + "Enfermeria");
        Program law = persistProgram(MARKER + "Derecho");
        enroll(persistStudent("Nurse", null, null), nursing, ProgramEnrollmentStatus.ENROLLED);
        enroll(persistStudent("NursePaused", null, null), nursing, ProgramEnrollmentStatus.PAUSED);
        enroll(persistStudent("Lawyer", null, null), law, ProgramEnrollmentStatus.ENROLLED);
        enroll(persistStudent("Dropout", null, null), nursing, ProgramEnrollmentStatus.WITHDRAWN);
        persistStudent("Loose", null, null);
        programId = nursing.getId();
    }

    private Long programId;

    @Test
    void programIdKeepsOnlyStudentsEnrolledInThatProgramWithoutWithdrawn() throws Exception {
        givenStudentsByProgramAndStatus();

        assertThat(listedLastnames(listing("/students").param("programId", programId.toString())))
                .containsExactly("Nurse", "NursePaused");
    }

    @Test
    void enrollmentStatusKeepsOnlyStudentsWithThatProgramEnrollmentStatus() throws Exception {
        givenStudentsByProgramAndStatus();

        assertThat(listedLastnames(listing("/students").param("enrollmentStatus", "PAUSED"))).containsExactly("NursePaused");
        assertThat(listedLastnames(listing("/students").param("enrollmentStatus", "WITHDRAWN"))).containsExactly("Dropout");
    }

    @Test
    void programIdAndEnrollmentStatusMustMatchTheSameEnrollment() throws Exception {
        givenStudentsByProgramAndStatus();

        assertThat(listedLastnames(listing("/students").param("programId", programId.toString()).param("enrollmentStatus", "ENROLLED")))
                .containsExactly("Nurse");
    }

    @Test
    void unknownEnrollmentStatusIsRejected() throws Exception {
        mockMvc.perform(listing("/students").param("enrollmentStatus", "NOPE")).andExpect(status().isBadRequest());
    }

    @Test
    void ageRangeIsInclusiveAndTurnsAgeOnTheBirthday() throws Exception {
        persistStudent("TurnsEighteenToday", bornYearsAgo(18, 0), null);
        persistStudent("TurnsEighteenTomorrow", bornYearsAgo(18, -1), null);
        persistStudent("TurnsNineteenToday", bornYearsAgo(19, 0), null);
        persistStudent("TurnsNineteenTomorrow", bornYearsAgo(19, -1), null);
        persistStudent("ThirtyYearsOld", bornYearsAgo(30, 0), null);

        assertThat(listedLastnames(listing("/students").param("ageFrom", "18").param("ageTo", "18")))
                .containsExactly("TurnsEighteenToday", "TurnsNineteenTomorrow");
    }

    @Test
    void studentWithoutBirthDateIsExcludedWhenAnyAgeFilterIsPresent() throws Exception {
        persistStudent("NoBirth", null, null);
        persistStudent("Age20", bornYearsAgo(20, 10), null);

        assertThat(listedLastnames(listing("/students").param("ageFrom", "0"))).containsExactly("Age20");
        assertThat(listedLastnames(listing("/students").param("ageTo", "99"))).containsExactly("Age20");
        assertThat(listedLastnames(listing("/students"))).containsExactly("Age20", "NoBirth");
    }

    @Test
    void invalidAgeRangeIsRejected() throws Exception {
        mockMvc.perform(listing("/students").param("ageFrom", "30").param("ageTo", "20")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("STUDENT_AGE_RANGE_INVALID"));
        mockMvc.perform(listing("/students").param("ageFrom", "-1")).andExpect(status().isBadRequest());
    }

    @Test
    void sexFilterMatchesStoredCodesAndNoDataCoversMissingBlankAndOtherValues() throws Exception {
        persistStudent("Fem", null, "F");
        persistStudent("FemLower", null, "f");
        persistStudent("Masc", null, "M");
        persistStudent("NoData", null, null);
        persistStudent("Blank", null, " ");
        persistStudent("Other", null, "X");

        assertThat(listedLastnames(listing("/students").param("sex", "FEMALE"))).containsExactly("Fem", "FemLower");
        assertThat(listedLastnames(listing("/students").param("sex", "MALE"))).containsExactly("Masc");
        assertThat(listedLastnames(listing("/students").param("sex", "NO_DATA"))).containsExactly("Blank", "NoData", "Other");
    }

    @Test
    void sexFilterRejectsValuesOutsideTheCatalog() throws Exception {
        mockMvc.perform(listing("/students").param("sex", "X")).andExpect(status().isBadRequest());
    }

    @Test
    void exportAppliesTheSameFiltersAsTheListing() throws Exception {
        givenStudentsByProgramAndStatus();
        persistStudent("Fem", bornYearsAgo(25, 0), "F");
        persistStudent("Masc", bornYearsAgo(25, 0), "M");
        persistStudent("Old", bornYearsAgo(60, 0), "F");

        List<String[]> filters = List.of(
                new String[]{"programId", programId.toString()},
                new String[]{"enrollmentStatus", "PAUSED"},
                new String[]{"sex", "FEMALE"},
                new String[]{"ageFrom", "20"},
                new String[]{"ageTo", "30"},
                new String[]{"missingDocuments", "true"},
                new String[]{"career", MARKER + "Derecho"});
        for (String[] filter : filters) {
            List<String> listed = listedLastnames(listing("/students").param(filter[0], filter[1]));
            List<String> exported = exportedLastnames(listing("/students/export").param(filter[0], filter[1]));
            assertThat(exported).as(filter[0]).isEqualTo(listed);
        }
        assertThat(exportedLastnames(listing("/students/export").param("sex", "FEMALE").param("ageTo", "30"))).containsExactly("Fem");
    }
}
