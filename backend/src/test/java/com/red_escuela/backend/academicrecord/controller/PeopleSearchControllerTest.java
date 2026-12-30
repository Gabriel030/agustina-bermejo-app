package com.red_escuela.backend.academicrecord.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PeopleSearchControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtService jwtService;

    private Institution institution;

    private Institution institution() {
        if (institution == null) {
            institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            entityManager.flush();
        }
        return institution;
    }

    private Person persistPerson(String username, String name, String lastname, String dni, String roleName, StatusType status) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername(username);
        person.setName(name);
        person.setLastname(lastname);
        person.setDni(dni);
        person.setEmail(username + "@example.com");
        person.setAuthProvider(AuthProvider.LOCAL);
        person.setAddress(address);
        person.setStatus(status);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private Student persistStudent(String username, String name, String lastname, String dni, StatusType status) {
        Person person = persistPerson(username, name, lastname, dni, "ALUMNO", status);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution());
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        entityManager.flush();
        return student;
    }

    private String tokenOf(String username, String roleName) {
        return jwtService.generateAccessToken(persistPerson(username, "Actor", "Prueba", null, roleName, StatusType.ACTIVE));
    }

    private void enroll(Student student) {
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(new CycleTestFixtures(entityManager).program());
        enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(java.time.LocalDateTime.now().minusMonths(1));
        entityManager.persist(enrollment);
        entityManager.flush();
    }

    @Test
    void searchWithoutReadPermissionIsForbidden() throws Exception {
        mockMvc.perform(get("/people/search").param("q", "ramirez").header("Authorization", "Bearer " + tokenOf("alumno.search", "ALUMNO")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/people/search").param("q", "ramirez").header("Authorization", "Bearer " + tokenOf("docente.search", "DOCENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void accessIsGrantedToPreceptorAndDeniedToTeacherAndStudent() throws Exception {
        mockMvc.perform(get("/me/people-search-access").header("Authorization", "Bearer " + tokenOf("preceptor.access", "PRECEPTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students").value(true));
        mockMvc.perform(get("/me/people-search-access").header("Authorization", "Bearer " + tokenOf("docente.access", "DOCENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students").value(false))
                .andExpect(jsonPath("$.prospects").value(false))
                .andExpect(jsonPath("$.staff").value(false));
        mockMvc.perform(get("/me/people-search-access").header("Authorization", "Bearer " + tokenOf("alumno.access", "ALUMNO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students").value(false));
    }

    @Test
    void searchIgnoresAccentsAndRequiresEveryWordInAnyOrder() throws Exception {
        persistStudent("lucia.ramirez", "Lucía", "Ramírez", "38112045", StatusType.ACTIVE);
        persistStudent("martin.ramirez", "Martín", "Ramírez", "36904118", StatusType.ACTIVE);
        String token = tokenOf("preceptor.words", "PRECEPTOR");

        mockMvc.perform(get("/people/search").param("q", "ramirez").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students.items.length()").value(2));
        mockMvc.perform(get("/people/search").param("q", "ramirez lucia").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items.length()").value(1))
                .andExpect(jsonPath("$.students.items[0].firstName").value("Lucía"));
        mockMvc.perform(get("/people/search").param("q", "lucia ramirez").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items.length()").value(1));
    }

    @Test
    void searchFindsByDni() throws Exception {
        persistStudent("dni.search", "Ana", "Gómez", "40555777", StatusType.ACTIVE);
        String token = tokenOf("preceptor.dni", "PRECEPTOR");

        mockMvc.perform(get("/people/search").param("q", "4055577").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items[0].dni").value("40555777"));
    }

    @Test
    void queryShorterThanTwoCharactersReturnsNoItems() throws Exception {
        persistStudent("short.search", "Ana", "Gómez", "40555888", StatusType.ACTIVE);
        String token = tokenOf("preceptor.short", "PRECEPTOR");

        mockMvc.perform(get("/people/search").param("q", "a").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students.items.length()").value(0));
        mockMvc.perform(get("/people/search").param("q", "   ").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items.length()").value(0));
    }

    @Test
    void resultsCapAtEightButReportTheTotal() throws Exception {
        for (int i = 0; i < 10; i++) {
            persistStudent("cap.search" + i, "Persona" + i, "Topada", "4090000" + i, StatusType.ACTIVE);
        }
        String token = tokenOf("preceptor.cap", "PRECEPTOR");

        mockMvc.perform(get("/people/search").param("q", "topada").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items.length()").value(8))
                .andExpect(jsonPath("$.students.total").value(10));
    }

    @Test
    void withdrawnStudentIsMarkedAndTheReasonIsNotExposed() throws Exception {
        persistStudent("baja.search", "Rosa", "Bajada", "40111222", StatusType.DELETED);
        String token = tokenOf("administrativo.baja", "ADMINISTRATIVO");

        mockMvc.perform(get("/people/search").param("q", "bajada").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items[0].withdrawn").value(true))
                .andExpect(jsonPath("$.students.items[0].withdrawalReason").doesNotExist());
    }

    @Test
    void studentShowsEachEnrollmentWithItsStatusAndAStudentWithoutEnrollmentsHasNone() throws Exception {
        Student enrolled = persistStudent("enrolled.search", "Eva", "Inscripta", "40222333", StatusType.ACTIVE);
        enroll(enrolled);
        persistStudent("bare.search", "Eva", "Sinmatricula", "40222444", StatusType.ACTIVE);
        String token = tokenOf("preceptor.enroll", "PRECEPTOR");

        mockMvc.perform(get("/people/search").param("q", "inscripta").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items[0].enrollments[0].kind").value("PROGRAM"))
                .andExpect(jsonPath("$.students.items[0].enrollments[0].status").value("ENROLLED"));
        mockMvc.perform(get("/people/search").param("q", "sinmatricula").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items[0].enrollments.length()").value(0));
    }

    @Test
    void groupsWithoutPermissionAreOmittedAndHiddenMatchesAreNotReported() throws Exception {
        persistPerson("staff.hidden", "Silvia", "Oculta", "30111222", "DOCENTE", StatusType.ACTIVE);
        String token = tokenOf("preceptor.groups", "PRECEPTOR");

        mockMvc.perform(get("/people/search").param("q", "oculta").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.students").exists())
                .andExpect(jsonPath("$.prospects").exists())
                .andExpect(jsonPath("$.staff").doesNotExist());
    }

    @Test
    void administrativeFindsStaffByNameAndSeesTheirRole() throws Exception {
        persistPerson("staff.visible", "Marta", "Visible", "30222333", "DOCENTE", StatusType.ACTIVE);
        String token = tokenOf("administrativo.staff", "ADMINISTRATIVO");

        mockMvc.perform(get("/people/search").param("q", "visible marta").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.staff.items.length()").value(1))
                .andExpect(jsonPath("$.staff.items[0].roles[0]").value("DOCENTE"));
    }

    @Test
    void personWhoIsStudentAndStaffAppearsInEachGroupSeparately() throws Exception {
        Student student = persistStudent("dual.search", "Silvia", "Doble", "30999000", StatusType.ACTIVE);
        student.getPerson().getRoles().add(roleRepository.findByName("PRECEPTOR").orElseThrow());
        entityManager.flush();
        String token = tokenOf("director.dual", "DIRECTOR");

        mockMvc.perform(get("/people/search").param("q", "doble").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.students.items.length()").value(1))
                .andExpect(jsonPath("$.staff.items.length()").value(1))
                .andExpect(jsonPath("$.staff.items[0].roles[0]").value("PRECEPTOR"));
    }
}
