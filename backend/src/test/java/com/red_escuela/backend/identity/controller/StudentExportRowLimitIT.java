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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "app.export.max-rows=3")
@Transactional
class StudentExportRowLimitIT extends AbstractIntegrationTest {

    private static final String MARKER = "Zzlimite";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;

    private String token;

    @BeforeEach
    void persistAdministrative() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("administrativo.limite");
        person.setEmail("administrativo.limite@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName("ADMINISTRATIVO").orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        token = "Bearer " + jwtService.generateAccessToken(person);
    }

    private void persistStudents(int count) {
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        for (int index = 0; index < count; index++) {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Ana");
            person.setLastname(MARKER + index);
            person.setDni("32" + String.format("%06d", index));
            person.setUsername(person.getDni());
            person.setEmail(person.getDni() + "@example.com");
            person.setAuthProvider(AuthProvider.LOCAL);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            person.getRoles().add(roleRepository.findByName("ALUMNO").orElseThrow());
            entityManager.persist(person);
            Student student = new Student();
            student.setPerson(person);
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
        }
        entityManager.flush();
    }

    @Test
    void aResultEqualToTheLimitIsDownloaded() throws Exception {
        persistStudents(3);

        mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "xlsx").header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void aResultAboveTheLimitIsNotDownloadedAndTheLimitAndTotalAreReported() throws Exception {
        persistStudents(4);

        mockMvc.perform(get("/students/export").param("search", MARKER).param("format", "xlsx").header("Authorization", token))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EXPORT_ROW_LIMIT_EXCEEDED"))
                .andExpect(jsonPath("$.details.maxRows").value(3))
                .andExpect(jsonPath("$.details.totalRows").value(4));
    }
}
