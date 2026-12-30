package com.red_escuela.backend.academicstructure.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.domain.TermType;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.GradeMode;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Syllabus;
import com.red_escuela.backend.academicstructure.domain.SyllabusOriginKind;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SyllabusControllerTest extends AbstractIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String tokenWithRole(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("syllabus-" + roleName.toLowerCase() + "-" + System.nanoTime());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private Subject persistSubject() {
        String code = String.format("S%03d", SEQUENCE.incrementAndGet() % 1000);
        Subject subject = Subject.builder().name("Materia " + code + System.nanoTime()).code(code).weeklyHours(4)
                .gradeMode(GradeMode.NUMERIC).build();
        entityManager.persist(subject);
        entityManager.flush();
        return subject;
    }

    private CourseSubject persistCourseSubject() {
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setDescription("Term del curso");
        term.setType(TermType.FIRST_SEMESTER);
        term.setStartDate(LocalDateTime.now());
        term.setEndDate(LocalDateTime.now().plusMonths(2));
        entityManager.persist(term);
        Course course = new Course();
        course.setName("Curso " + System.nanoTime());
        course.setTerm(term);
        course.setCapacity(20);
        course.setIsActive(StatusType.ACTIVE);
        entityManager.persist(course);
        CourseSubject courseSubject = new CourseSubject();
        courseSubject.setCourse(course);
        courseSubject.setName("Módulo " + System.nanoTime());
        courseSubject.setStatus(StatusType.ACTIVE);
        entityManager.persist(courseSubject);
        entityManager.flush();
        return courseSubject;
    }

    private static String draftBody(String unitTitle, String introduction) {
        return "{\"formationGroup\":\"Campo específico\",\"formationOrder\":1,\"introduction\":\"" + introduction + "\","
                + "\"resolutionHours\":128,\"weeklyModules\":4,\"learningOutcomes\":[\"Logro uno\",\"Logro dos\"],"
                + "\"units\":[{\"title\":\"" + unitTitle + "\",\"content\":\"Contenido\",\"topics\":[\"Tema 1\"]}],"
                + "\"references\":[{\"kind\":\"BASIC\",\"text\":\"Libro\"}]}";
    }

    private void saveDraft(String base, long id, String token, String body) throws Exception {
        mockMvc.perform(put(base + "/{id}/syllabus/draft", id).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", token).content(body)).andExpect(status().isOk());
    }

    private void publish(String base, long id, String token) throws Exception {
        mockMvc.perform(post(base + "/{id}/syllabus/publish", id).header("Authorization", token)).andExpect(status().isOk());
    }

    private void associate(String base, long id, long sourceId, String token) throws Exception {
        mockMvc.perform(put(base + "/{id}/syllabus/association", id).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", token).content("{\"sourceId\":" + sourceId + "}")).andExpect(status().isOk());
    }

    @Test
    void subjectWithoutProgramReturnsEmptyView() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();

        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.syllabusId").doesNotExist())
                .andExpect(jsonPath("$.current").doesNotExist()).andExpect(jsonPath("$.versions").isEmpty());
        mockMvc.perform(get("/subjects/{id}", subject.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.syllabus").doesNotExist());
    }

    @Test
    void savingDraftCreatesOwnProgramThatPublishesAndShowsInSubjectDetail() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();

        saveDraft("/subjects", subject.getId(), token, draftBody("Unidad 1", "Alcances"));
        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.relation").value("OWN")).andExpect(jsonPath("$.current").doesNotExist())
                .andExpect(jsonPath("$.draft.number").value(1)).andExpect(jsonPath("$.draft.status").value("DRAFT"))
                .andExpect(jsonPath("$.draft.units[0].topics[0]").value("Tema 1"));

        publish("/subjects", subject.getId(), token);

        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.current.number").value(1)).andExpect(jsonPath("$.current.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.draft").doesNotExist()).andExpect(jsonPath("$.origin.id").value(subject.getId()))
                .andExpect(jsonPath("$.origin.kind").value("SUBJECT")).andExpect(jsonPath("$.sharedByCount").value(0));
        mockMvc.perform(get("/subjects/{id}", subject.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.syllabus.number").value(1))
                .andExpect(jsonPath("$.syllabus.introduction").value("Alcances"));
        mockMvc.perform(get("/subjects/{id}/syllabus/versions/1", subject.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.learningOutcomes[1]").value("Logro dos"));
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from audit_log where action in ('SYLLABUS_DRAFT_SAVED','SYLLABUS_PUBLISHED') and entity_type = 'SYLLABUS'",
                Integer.class)).isEqualTo(2);
    }

    @Test
    void draftFromCurrentCopiesPublishedVersionAndRejectsASecondDraft() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), token, draftBody("Unidad 1", "Alcances"));
        publish("/subjects", subject.getId(), token);

        mockMvc.perform(post("/subjects/{id}/syllabus/draft-from-current", subject.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.number").value(2))
                .andExpect(jsonPath("$.introduction").value("Alcances")).andExpect(jsonPath("$.units[0].title").value("Unidad 1"));
        mockMvc.perform(post("/subjects/{id}/syllabus/draft-from-current", subject.getId()).header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_DRAFT_ALREADY_EXISTS"));
    }

    @Test
    void publishingWithUnitsWithoutTitleReportsHowManyAndKeepsTheDraft() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), token, draftBody("", "Alcances"));

        mockMvc.perform(post("/subjects/{id}/syllabus/publish", subject.getId()).header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_UNITS_WITHOUT_TITLE"))
                .andExpect(jsonPath("$.details.unitsWithoutTitle").value(1));
        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.draft.number").value(1)).andExpect(jsonPath("$.current").doesNotExist());
    }

    @Test
    void associatedSubjectSeesNewVersionWhenOriginPublishesAndCannotEdit() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject origin = persistSubject();
        Subject associated = persistSubject();
        saveDraft("/subjects", origin.getId(), token, draftBody("Unidad 1", "Versión uno"));
        publish("/subjects", origin.getId(), token);

        associate("/subjects", associated.getId(), origin.getId(), token);

        mockMvc.perform(get("/subjects/{id}/syllabus", associated.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.relation").value("ASSOCIATED")).andExpect(jsonPath("$.origin.id").value(origin.getId()))
                .andExpect(jsonPath("$.current.introduction").value("Versión uno"));
        mockMvc.perform(put("/subjects/{id}/syllabus/draft", associated.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(draftBody("X", "Y")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_READ_ONLY_ASSOCIATED"));
        mockMvc.perform(post("/subjects/{id}/syllabus/publish", associated.getId()).header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_READ_ONLY_ASSOCIATED"));

        mockMvc.perform(post("/subjects/{id}/syllabus/draft-from-current", origin.getId()).header("Authorization", token))
                .andExpect(status().isOk());
        saveDraft("/subjects", origin.getId(), token, draftBody("Unidad 1", "Versión dos"));
        publish("/subjects", origin.getId(), token);

        mockMvc.perform(get("/subjects/{id}/syllabus", associated.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.current.number").value(2)).andExpect(jsonPath("$.current.introduction").value("Versión dos"))
                .andExpect(jsonPath("$.draft").doesNotExist());
        mockMvc.perform(get("/subjects/{id}/syllabus", origin.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.sharedByCount").value(1)).andExpect(jsonPath("$.versions.length()").value(2));
        mockMvc.perform(get("/subjects/{id}", associated.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.syllabus.introduction").value("Versión dos"));
    }

    @Test
    void associatedHolderDoesNotSeeTheOriginDraft() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject origin = persistSubject();
        Subject associated = persistSubject();
        saveDraft("/subjects", origin.getId(), token, draftBody("Unidad 1", "Versión uno"));
        publish("/subjects", origin.getId(), token);
        associate("/subjects", associated.getId(), origin.getId(), token);
        mockMvc.perform(post("/subjects/{id}/syllabus/draft-from-current", origin.getId()).header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/subjects/{id}/syllabus", associated.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.draft").doesNotExist()).andExpect(jsonPath("$.versions.length()").value(1));
        mockMvc.perform(get("/subjects/{id}/syllabus/versions/2", associated.getId()).header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void associationRejectsItselfSourceWithoutProgramOwnProgramAndKindMismatch() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject withProgram = persistSubject();
        Subject withoutProgram = persistSubject();
        Subject other = persistSubject();
        saveDraft("/subjects", withProgram.getId(), token, draftBody("Unidad 1", "A"));
        saveDraft("/subjects", other.getId(), token, draftBody("Unidad 1", "B"));

        mockMvc.perform(put("/subjects/{id}/syllabus/association", withProgram.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content("{\"sourceId\":" + withProgram.getId() + "}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SYLLABUS_SELF_ASSOCIATION"));
        mockMvc.perform(put("/subjects/{id}/syllabus/association", withoutProgram.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content("{\"sourceId\":" + persistSubject().getId() + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_SOURCE_WITHOUT_PROGRAM"));
        mockMvc.perform(put("/subjects/{id}/syllabus/association", withProgram.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content("{\"sourceId\":" + other.getId() + "}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_OWN_PROGRAM_CANNOT_BE_REPLACED"));

        CourseSubject courseSubject = persistCourseSubject();
        saveDraft("/course-subjects", courseSubject.getId(), token, draftBody("Unidad 1", "C"));
        Syllabus courseSyllabus = entityManager.createQuery("from Syllabus where originKind = :kind and originId = :id", Syllabus.class)
                .setParameter("kind", SyllabusOriginKind.COURSE_SUBJECT).setParameter("id", courseSubject.getId()).getSingleResult();
        Subject crossed = persistSubject();
        crossed.setSyllabus(courseSyllabus);
        entityManager.flush();
        mockMvc.perform(put("/subjects/{id}/syllabus/association", withoutProgram.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content("{\"sourceId\":" + crossed.getId() + "}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SYLLABUS_KIND_MISMATCH"));
    }

    @Test
    void associatedSubjectCannotBeTheSourceOfItsOwnOriginProgram() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject origin = persistSubject();
        Subject associated = persistSubject();
        saveDraft("/subjects", origin.getId(), token, draftBody("Unidad 1", "A"));
        associate("/subjects", associated.getId(), origin.getId(), token);

        mockMvc.perform(put("/subjects/{id}/syllabus/association", origin.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content("{\"sourceId\":" + associated.getId() + "}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SYLLABUS_SELF_ASSOCIATION"));
    }

    @Test
    void dissociatingWithoutCopyLeavesSubjectWithoutProgram() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject origin = persistSubject();
        Subject associated = persistSubject();
        saveDraft("/subjects", origin.getId(), token, draftBody("Unidad 1", "A"));
        publish("/subjects", origin.getId(), token);
        associate("/subjects", associated.getId(), origin.getId(), token);

        mockMvc.perform(delete("/subjects/{id}/syllabus/association", associated.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.syllabusId").doesNotExist());

        mockMvc.perform(get("/subjects/{id}/syllabus", associated.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.syllabusId").doesNotExist());
        mockMvc.perform(get("/subjects/{id}/syllabus", origin.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.sharedByCount").value(0));
    }

    @Test
    void dissociatingWithCopyStartsOwnDraftFromTheCurrentVersionOfTheOrigin() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject origin = persistSubject();
        Subject associated = persistSubject();
        saveDraft("/subjects", origin.getId(), token, draftBody("Unidad 1", "Texto del origen"));
        publish("/subjects", origin.getId(), token);
        associate("/subjects", associated.getId(), origin.getId(), token);

        mockMvc.perform(delete("/subjects/{id}/syllabus/association?copyCurrent=true", associated.getId())
                        .header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.relation").value("OWN"))
                .andExpect(jsonPath("$.draft.number").value(1)).andExpect(jsonPath("$.draft.introduction").value("Texto del origen"))
                .andExpect(jsonPath("$.current").doesNotExist());

        saveDraft("/subjects", associated.getId(), token, draftBody("Unidad 1", "Texto propio"));
        mockMvc.perform(get("/subjects/{id}/syllabus", origin.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.current.introduction").value("Texto del origen"));
        assertThat(jdbcTemplate.queryForObject(
                "select count(*) from audit_log where action = 'SYLLABUS_DISSOCIATED' and entity_type = 'SYLLABUS'",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void dissociatingWhenNotAssociatedIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), token, draftBody("Unidad 1", "A"));

        mockMvc.perform(delete("/subjects/{id}/syllabus/association", subject.getId()).header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_NOT_ASSOCIATED"));
    }

    @Test
    void invalidDraftPayloadIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        String tooLong = "x".repeat(20001);

        mockMvc.perform(put("/subjects/{id}/syllabus/draft", subject.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(draftBody("Unidad", tooLong)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentCanReadButCannotWriteSubjectProgram() throws Exception {
        String admin = tokenWithRole("ADMINISTRATIVO");
        String student = tokenWithRole("ALUMNO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), admin, draftBody("Unidad 1", "A"));
        publish("/subjects", subject.getId(), admin);

        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", student)).andExpect(status().isOk());
        mockMvc.perform(put("/subjects/{id}/syllabus/draft", subject.getId()).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", student).content(draftBody("X", "Y"))).andExpect(status().isForbidden());
        mockMvc.perform(post("/subjects/{id}/syllabus/publish", subject.getId()).header("Authorization", student))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/subjects/{id}/syllabus/association", subject.getId()).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", student).content("{\"sourceId\":1}")).andExpect(status().isForbidden());
    }

    @Test
    void courseModulesFollowTheSameLifecycleWithTheirOwnPermission() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        String student = tokenWithRole("ALUMNO");
        CourseSubject origin = persistCourseSubject();
        CourseSubject associated = persistCourseSubject();

        saveDraft("/course-subjects", origin.getId(), token, draftBody("Módulo 1", "Temario del curso"));
        publish("/course-subjects", origin.getId(), token);
        associate("/course-subjects", associated.getId(), origin.getId(), token);

        mockMvc.perform(get("/course-subjects/{id}/syllabus", associated.getId()).header("Authorization", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.relation").value("ASSOCIATED"))
                .andExpect(jsonPath("$.origin.kind").value("COURSE_SUBJECT"))
                .andExpect(jsonPath("$.current.introduction").value("Temario del curso"));
        mockMvc.perform(get("/course-subjects/{id}", associated.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.syllabus.number").value(1));
        mockMvc.perform(put("/course-subjects/{id}/syllabus/draft", associated.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content(draftBody("X", "Y")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_READ_ONLY_ASSOCIATED"));
        mockMvc.perform(put("/course-subjects/{id}/syllabus/draft", origin.getId()).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", student).content(draftBody("X", "Y"))).andExpect(status().isForbidden());
        mockMvc.perform(put("/course-subjects/{id}/syllabus/association", associated.getId()).contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", token).content("{\"sourceId\":" + associated.getId() + "}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("SYLLABUS_SELF_ASSOCIATION"));

        mockMvc.perform(delete("/course-subjects/{id}/syllabus/association?copyCurrent=true", associated.getId())
                        .header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.relation").value("OWN"))
                .andExpect(jsonPath("$.draft.introduction").value("Temario del curso"));
    }

    @Test
    void readerWithoutManagePermissionSeesOnlyTheCurrentVersion() throws Exception {
        String manager = tokenWithRole("ADMINISTRATIVO");
        String student = tokenWithRole("ALUMNO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), manager, draftBody("Unidad 1", "Primera"));
        publish("/subjects", subject.getId(), manager);
        saveDraft("/subjects", subject.getId(), manager, draftBody("Unidad 1", "Segunda"));
        publish("/subjects", subject.getId(), manager);
        saveDraft("/subjects", subject.getId(), manager, draftBody("Unidad 1", "Borrador"));

        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.current.number").value(2))
                .andExpect(jsonPath("$.draft").doesNotExist()).andExpect(jsonPath("$.versions.length()").value(1));
        mockMvc.perform(get("/subjects/{id}/syllabus/versions/2", subject.getId()).header("Authorization", student))
                .andExpect(status().isOk());
        mockMvc.perform(get("/subjects/{id}/syllabus/versions/1", subject.getId()).header("Authorization", student))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/subjects/{id}/syllabus/versions/3", subject.getId()).header("Authorization", student))
                .andExpect(status().isNotFound());
    }

    @Test
    void directorSeesDraftAndHistory() throws Exception {
        String manager = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), manager, draftBody("Unidad 1", "Primera"));
        publish("/subjects", subject.getId(), manager);
        saveDraft("/subjects", subject.getId(), manager, draftBody("Unidad 1", "Borrador"));

        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", tokenWithRole("DIRECTOR")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.draft.number").value(2))
                .andExpect(jsonPath("$.versions.length()").value(2));
    }

    @Test
    void unknownSubjectReturnsNotFound() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");

        mockMvc.perform(get("/subjects/{id}/syllabus", 987654321L).header("Authorization", token)).andExpect(status().isNotFound());
        mockMvc.perform(get("/course-subjects/{id}/syllabus", 987654321L).header("Authorization", token)).andExpect(status().isNotFound());
    }

    @Test
    void discardingSubjectDraftKeepsPublishedVersion() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), token, draftBody("Unidad 1", "Versión uno"));
        publish("/subjects", subject.getId(), token);
        mockMvc.perform(post("/subjects/{id}/syllabus/draft-from-current", subject.getId()).header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/subjects/{id}/syllabus/draft", subject.getId()).header("Authorization", token))
                .andExpect(status().isNoContent()).andExpect(content().string(""));

        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.draft").doesNotExist())
                .andExpect(jsonPath("$.current.number").value(1)).andExpect(jsonPath("$.versions.length()").value(1));
    }

    @Test
    void discardingTheOnlySubjectDraftRemovesTheProgram() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), token, draftBody("Unidad 1", "A"));

        mockMvc.perform(delete("/subjects/{id}/syllabus/draft", subject.getId()).header("Authorization", token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/subjects/{id}/syllabus", subject.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.syllabusId").doesNotExist())
                .andExpect(jsonPath("$.draft").doesNotExist());
        saveDraft("/subjects", subject.getId(), token, draftBody("Unidad 1", "B"));
    }

    @Test
    void discardingSubjectDraftWhenThereIsNoneIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();
        saveDraft("/subjects", subject.getId(), token, draftBody("Unidad 1", "A"));
        publish("/subjects", subject.getId(), token);

        mockMvc.perform(delete("/subjects/{id}/syllabus/draft", subject.getId()).header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void discardingDraftOfSubjectWithoutProgramIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject subject = persistSubject();

        mockMvc.perform(delete("/subjects/{id}/syllabus/draft", subject.getId()).header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void discardingDraftOnAssociatedSubjectIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        Subject origin = persistSubject();
        Subject associated = persistSubject();
        saveDraft("/subjects", origin.getId(), token, draftBody("Unidad 1", "A"));
        publish("/subjects", origin.getId(), token);
        associate("/subjects", associated.getId(), origin.getId(), token);

        mockMvc.perform(delete("/subjects/{id}/syllabus/draft", associated.getId()).header("Authorization", token))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("SYLLABUS_READ_ONLY_ASSOCIATED"));
    }

    @Test
    void discardingCourseSubjectDraftKeepsPublishedVersion() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        CourseSubject courseSubject = persistCourseSubject();
        saveDraft("/course-subjects", courseSubject.getId(), token, draftBody("Unidad 1", "Versión uno"));
        publish("/course-subjects", courseSubject.getId(), token);
        mockMvc.perform(post("/course-subjects/{id}/syllabus/draft-from-current", courseSubject.getId())
                .header("Authorization", token)).andExpect(status().isOk());

        mockMvc.perform(delete("/course-subjects/{id}/syllabus/draft", courseSubject.getId()).header("Authorization", token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/course-subjects/{id}/syllabus", courseSubject.getId()).header("Authorization", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.draft").doesNotExist())
                .andExpect(jsonPath("$.current.number").value(1));
    }

    @Test
    void discardingCourseSubjectDraftWhenThereIsNoneIsRejected() throws Exception {
        String token = tokenWithRole("ADMINISTRATIVO");
        CourseSubject courseSubject = persistCourseSubject();
        saveDraft("/course-subjects", courseSubject.getId(), token, draftBody("Unidad 1", "A"));
        publish("/course-subjects", courseSubject.getId(), token);

        mockMvc.perform(delete("/course-subjects/{id}/syllabus/draft", courseSubject.getId()).header("Authorization", token))
                .andExpect(status().isNotFound());
    }
}
