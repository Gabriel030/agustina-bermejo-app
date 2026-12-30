package com.red_escuela.backend.evaluation.usecase.examboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class CreateExamBoardHttpIT extends AbstractIntegrationTest {

    private static final AtomicInteger DNI = new AtomicInteger(97000000);
    private static final LocalDateTime WEDNESDAY_EXAM = LocalDateTime.of(2026, 11, 25, 18, 0);
    private static final LocalDateTime SATURDAY_EXAM = LocalDateTime.of(2026, 11, 28, 10, 0);
    private static final LocalDateTime PAST_EXAM = LocalDateTime.of(2026, 11, 2, 18, 0);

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

    private Long subjectId;
    private Long termId;
    private Long firstInstructorId;
    private Long secondInstructorId;
    private Long outsiderInstructorId;
    private Long inactiveInstructorId;
    private String subdirectorToken;
    private Long actorPersonId;

    @BeforeEach
    void seedReferences() {
        MutableClock.INSTANCE.setDateTime(LocalDateTime.of(2026, 11, 10, 10, 0));
        transactions.executeWithoutResult(status -> {
            Subject subject = new Subject();
            subject.setCode(TestSubjectCodes.next());
            subject.setName("MateriaAltaMesa");
            entityManager.persist(subject);
            subjectId = subject.getId();
            Term term = TermFixtures.newTerm();
            term.setYear(2026);
            term.setDescription("2026-1C");
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            termId = term.getId();
            firstInstructorId = persistInstructor();
            secondInstructorId = persistInstructor();
            outsiderInstructorId = persistInstructor();
            inactiveInstructorId = persistInstructor();
            SubjectSection section = new SubjectSection();
            section.setName("ComisionAltaMesa");
            section.setSubject(subject);
            section.setTerm(term);
            section.setStatus(StatusType.ACTIVE);
            entityManager.persist(section);
            teach(section, firstInstructorId);
            teach(section, secondInstructorId);
            teach(section, inactiveInstructorId);
            entityManager.flush();
            jdbc.update("update person set status = 'INACTIVE' where id = (select person_id from instructor where id = ?)", inactiveInstructorId);
            Person subdirector = persistSubdirector();
            actorPersonId = subdirector.getId();
            subdirectorToken = jwtService.generateAccessToken(subdirector);
        });
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from exam_board_audit where exam_board_id in (select id from exam_board where subject_id = ?)", subjectId);
        jdbc.update("delete from exam_board_instructor where exam_board_id in (select id from exam_board where subject_id = ?)", subjectId);
        jdbc.update("delete from exam_board where subject_id = ?", subjectId);
        jdbc.update("delete from subject_section_instructor where program_section_id in (select id from subject_section where subject_id = ?)", subjectId);
        jdbc.update("delete from subject_section where subject_id = ?", subjectId);
        jdbc.update("delete from instructor where id in (?, ?, ?, ?)", firstInstructorId, secondInstructorId, outsiderInstructorId, inactiveInstructorId);
        jdbc.update("delete from subject where id = ?", subjectId);
    }

    private void teach(SubjectSection section, Long instructorId) {
        SubjectSectionInstructor assignment = new SubjectSectionInstructor();
        assignment.setSection(section);
        assignment.setInstructor(entityManager.getReference(Instructor.class, instructorId));
        assignment.setRole(InstructorRole.LEAD);
        entityManager.persist(assignment);
    }

    private Person persistSubdirector() {
        String suffix = UUID.randomUUID().toString();
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Subdirector");
        person.setLastname(suffix);
        person.setDni(suffix.substring(0, 12));
        person.setUsername("examboard." + suffix);
        person.setEmail("examboard." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName("SUBDIRECTOR").orElseThrow());
        entityManager.persist(person);
        return person;
    }

    private Long persistInstructor() {
        String dni = String.valueOf(DNI.incrementAndGet());
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Tribunal");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        Instructor instructor = new Instructor();
        instructor.setPerson(person);
        entityManager.persist(instructor);
        return instructor.getId();
    }

    private RequestPostProcessor administrativo() {
        return user(String.valueOf(actorPersonId)).roles("ADMINISTRATIVO");
    }

    private ResultActions createBoard(RequestPostProcessor authentication, LocalDateTime examDate, List<Long> instructorIds) throws Exception {
        String tribunal = instructorIds == null ? "" : ",\"tribunalInstructorIds\":" + instructorIds;
        String body = "{\"subjectId\":" + subjectId + ",\"termId\":" + termId
                + ",\"examDate\":\"" + examDate + "\"" + tribunal + "}";
        return mockMvc.perform(post("/exam-boards").with(authentication)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static RequestPostProcessor bearer(String token) {
        return request -> {
            request.addHeader("Authorization", "Bearer " + token);
            return request;
        };
    }

    private int boardCount() {
        return jdbc.queryForObject("select count(*) from exam_board where subject_id = ?", Integer.class, subjectId);
    }

    private int tribunalCount() {
        return jdbc.queryForObject("select count(*) from exam_board_instructor where exam_board_id in (select id from exam_board where subject_id = ?)", Integer.class, subjectId);
    }

    @Test
    void givenTribunalInstructorIds_whenCreatingExamBoard_thenBoardAndTribunalAreStoredTogether() throws Exception {
        createBoard(administrativo(), WEDNESDAY_EXAM, List.of(firstInstructorId, secondInstructorId))
                .andExpect(status().isCreated());

        assertThat(boardCount()).isEqualTo(1);
        assertThat(tribunalCount()).isEqualTo(2);
    }

    @Test
    void givenNoTribunalField_whenCreatingExamBoard_thenBoardIsCreatedWithoutTribunal() throws Exception {
        createBoard(administrativo(), WEDNESDAY_EXAM, null).andExpect(status().isCreated());

        assertThat(boardCount()).isEqualTo(1);
        assertThat(tribunalCount()).isZero();
    }

    @Test
    void givenRepeatedInstructorId_whenCreatingExamBoard_thenInstructorIsAssignedOnce() throws Exception {
        createBoard(administrativo(), WEDNESDAY_EXAM, List.of(firstInstructorId, firstInstructorId))
                .andExpect(status().isCreated());

        assertThat(tribunalCount()).isEqualTo(1);
    }

    @Test
    void givenUnknownInstructorAfterValidOne_whenCreatingExamBoard_thenNothingIsStored() throws Exception {
        createBoard(administrativo(), WEDNESDAY_EXAM, List.of(firstInstructorId, 999999999L))
                .andExpect(status().is4xxClientError());

        assertThat(boardCount()).isZero();
        assertThat(tribunalCount()).isZero();
    }

    @Test
    void givenPastExamDate_whenCreatingExamBoard_thenRejectedWithDateInPastCode() throws Exception {
        createBoard(administrativo(), PAST_EXAM, List.of(firstInstructorId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EXAM_BOARD_DATE_IN_PAST"));

        assertThat(boardCount()).isZero();
    }

    @Test
    void givenWeekendExamDate_whenCreatingExamBoard_thenItIsAccepted() throws Exception {
        createBoard(administrativo(), SATURDAY_EXAM, List.of(firstInstructorId)).andExpect(status().isCreated());

        assertThat(boardCount()).isEqualTo(1);
    }

    @Test
    void givenSubdirectorRole_whenCreatingExamBoardWithTribunal_thenItIsAllowed() throws Exception {
        createBoard(bearer(subdirectorToken), WEDNESDAY_EXAM, List.of(firstInstructorId)).andExpect(status().isCreated());

        assertThat(tribunalCount()).isEqualTo(1);
    }

    @Test
    void givenInstructorWhoDoesNotTeachTheSubject_whenCreatingExamBoardWithTribunal_thenRejectedAndNothingIsStored() throws Exception {
        createBoard(administrativo(), WEDNESDAY_EXAM, List.of(firstInstructorId, outsiderInstructorId))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EXAM_BOARD_TRIBUNAL_INSTRUCTOR_NOT_QUALIFIED"));

        assertThat(boardCount()).isZero();
        assertThat(tribunalCount()).isZero();
    }

    @Test
    void givenInactiveInstructor_whenCreatingExamBoardWithTribunal_thenRejectedAndNothingIsStored() throws Exception {
        createBoard(administrativo(), WEDNESDAY_EXAM, List.of(inactiveInstructorId))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EXAM_BOARD_TRIBUNAL_INSTRUCTOR_INACTIVE"));

        assertThat(boardCount()).isZero();
    }

    @Test
    void givenInstructorWhoDoesNotTeachTheSubject_whenAssigningTribunalToExistingBoard_thenRejected() throws Exception {
        createBoard(administrativo(), WEDNESDAY_EXAM, null).andExpect(status().isCreated());
        Long boardId = jdbc.queryForObject("select id from exam_board where subject_id = ?", Long.class, subjectId);

        mockMvc.perform(post("/exam-boards/" + boardId + "/tribunal").with(administrativo())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instructorId\":" + outsiderInstructorId + "}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("EXAM_BOARD_TRIBUNAL_INSTRUCTOR_NOT_QUALIFIED"));

        assertThat(tribunalCount()).isZero();
    }
}
