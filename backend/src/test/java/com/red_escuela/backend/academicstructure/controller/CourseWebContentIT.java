package com.red_escuela.backend.academicstructure.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class CourseWebContentIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RoleRepository roleRepository;

    private Long courseId;
    private Long otherCourseId;
    private String adminToken;

    @BeforeEach
    void createCoursesAndStaff() {
        transactions.executeWithoutResult(status -> {
            adminToken = jwtService.generateAccessToken(persistPerson("ADMINISTRATIVO"));
        });
        courseId = insertCourse();
        otherCourseId = insertCourse();
    }

    @Test
    void courseWithoutWebContentListsEverySectionAsVisible() throws Exception {
        read(courseId)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tagline").value(nullValue()))
                .andExpect(jsonPath("$.showSeats").value(false))
                .andExpect(jsonPath("$.sections[*].key").value(
                        contains("HOW_IT_IS_STUDIED", "STUDY_PLAN", "CERTIFICATE_AND_OUTCOMES", "FAQ")));
    }

    @Test
    void savedContentKeepsQuestionAndSectionOrder() throws Exception {
        save(courseId, body(slug(), """
                [{"question":"Primera","answer":"Uno"},{"question":"Segunda","answer":"Dos"}]""", """
                [{"key":"FAQ","visible":false},{"key":"STUDY_PLAN","visible":true},{"key":"FAQ","visible":true}]"""))
                .andExpect(status().isOk());
        save(courseId, body(slug(), """
                [{"question":"Segunda","answer":"Dos"},{"question":"Primera","answer":"Uno"}]""", """
                [{"key":"FAQ","visible":false},{"key":"STUDY_PLAN","visible":true}]"""))
                .andExpect(status().isOk());

        read(courseId)
                .andExpect(jsonPath("$.tagline").value("Aprender"))
                .andExpect(jsonPath("$.faqs[*].question").value(contains("Segunda", "Primera")))
                .andExpect(jsonPath("$.sections[*].key").value(
                        contains("FAQ", "STUDY_PLAN", "HOW_IT_IS_STUDIED", "CERTIFICATE_AND_OUTCOMES")))
                .andExpect(jsonPath("$.sections[0].visible").value(false));
    }

    @Test
    void pageAddressUsedByAnotherCourseIsRejected() throws Exception {
        String slug = slug();
        save(courseId, body(slug, "[]", "[]")).andExpect(status().isOk());

        save(otherCourseId, body(slug, "[]", "[]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COURSE_WEB_SLUG_TAKEN"));
        save(courseId, body(slug, "[]", "[]")).andExpect(status().isOk());
    }

    @Test
    void pageAddressWithSpacesIsRejected() throws Exception {
        save(courseId, body("Curso Nuevo", "[]", "[]")).andExpect(status().isBadRequest());
    }

    @Test
    void unknownCourseHasNoWebContent() throws Exception {
        read(-1L).andExpect(status().isNotFound());
        save(-1L, body(slug(), "[]", "[]")).andExpect(status().isNotFound());
    }

    private ResultActions read(Long id) throws Exception {
        return mockMvc.perform(get("/courses/" + id + "/web-content").header("Authorization", "Bearer " + adminToken));
    }

    private ResultActions save(Long id, String body) throws Exception {
        return mockMvc.perform(put("/courses/" + id + "/web-content").header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String slug() {
        return "curso-" + UUID.randomUUID();
    }

    private static String body(String slug, String faqs, String sections) {
        return """
                {"tagline":"  Aprender  ","slug":"%s","featured":true,"showSeats":false,"faqs":%s,"sections":%s}"""
                .formatted(slug, faqs, sections);
    }

    private Long insertCourse() {
        return transactions.execute(status -> {
            Long termId = new CycleTestFixtures(entityManager).term(2027).getId();
            entityManager.flush();
            return jdbc.queryForObject(
                    "insert into course (name, term_id, status, currency, visible_in_catalog) "
                            + "values (?, ?, 'ACTIVE', 'ARS', false) returning id",
                    Long.class, "Curso " + UUID.randomUUID(), termId);
        });
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
