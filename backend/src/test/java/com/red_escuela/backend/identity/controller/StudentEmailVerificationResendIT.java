package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.EmailVerificationTokenRepository;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentEmailVerificationResendIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    private Person persistPerson(String username, String dni, String... roleNames) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Nombre");
        person.setLastname("Apellido");
        person.setDni(dni);
        person.setUsername(username);
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        for (String roleName : roleNames) {
            person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        }
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private Student persistStudentOf(Person person) {
        Institution institution = new Institution();
        institution.setName("Instituto " + person.getUsername());
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        entityManager.flush();
        return student;
    }

    private String administrativeToken() {
        return jwtService.generateAccessToken(persistPerson("admin.actor", "40000001", "ADMINISTRATIVO"));
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request, String token) throws Exception {
        return mockMvc.perform(request.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)).andReturn().getResponse();
    }

    private Student unverifiedStudent(String username, String dni, String... roleNames) {
        Person person = persistPerson(username, dni, roleNames);
        person.setEmailVerified(false);
        return persistStudentOf(person);
    }

    private MockHttpServletResponse resend(Student student, String token) throws Exception {
        return send(post("/students/{id}/email-verification/resend", student.getId()), token);
    }

    @Test
    void staffResendsTheVerificationOnceAndMustWaitBeforeTheNextOne() throws Exception {
        Student student = unverifiedStudent("unverified.student", "40000101", "ALUMNO");
        String token = administrativeToken();

        MockHttpServletResponse first = resend(student, token);
        MockHttpServletResponse second = resend(student, token);

        assertThat(first.getStatus()).isEqualTo(202);
        assertThat(second.getStatus()).isEqualTo(429);
        assertThat(second.getContentAsString()).contains("EMAIL_VERIFICATION_RESEND_TOO_SOON");
        assertThat(emailVerificationTokenRepository.findAll()).hasSize(1);
    }

    @Test
    void aVerifiedEmailIsNotResent() throws Exception {
        Person person = persistPerson("verified.student", "40000102", "ALUMNO");
        person.setEmailVerified(true);
        Student student = persistStudentOf(person);

        MockHttpServletResponse response = resend(student, administrativeToken());

        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentAsString()).contains("EMAIL_ALREADY_VERIFIED");
        assertThat(emailVerificationTokenRepository.findAll()).isEmpty();
    }

    @Test
    void theStudentRecordOfADirectorIsNotReachable() throws Exception {
        Student student = unverifiedStudent("director.learner", "40000103", "DIRECTOR", "ALUMNO");

        MockHttpServletResponse response = resend(student, administrativeToken());

        assertThat(response.getStatus()).isEqualTo(404);
        assertThat(emailVerificationTokenRepository.findAll()).isEmpty();
    }

    @Test
    void theStudentRecordReportsTheAccountStatus() throws Exception {
        Student student = unverifiedStudent("never.signed", "40000104", "ALUMNO");

        MockHttpServletResponse response = send(get("/students/{id}", student.getId()), administrativeToken());

        assertThat(response.getContentAsString()).contains("\"accountStatus\":\"NEVER_SIGNED_IN\"");
    }
}
