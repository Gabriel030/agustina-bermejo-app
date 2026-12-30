package com.red_escuela.backend.chat;

import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ChatApiIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private ChatTestFixtures fixtures;
    private SubjectSection section;
    private Person director;
    private Person student;
    private Person teacher;

    @BeforeEach
    void seedPeople() {
        fixtures = new ChatTestFixtures(entityManager, roleRepository);
        section = fixtures.activeSection();
        director = fixtures.personWithRole("DIRECTOR");
        student = fixtures.studentPerson();
        fixtures.enroll(student, section);
        teacher = fixtures.teacherOf(section);
    }

    private String tokenOf(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private ResultActions startConversation(Person actor, Person target) throws Exception {
        return mockMvc.perform(post("/conversations").header("Authorization", tokenOf(actor)).contentType(APPLICATION_JSON)
                .content("{\"participantPersonId\":" + target.getId() + "}"));
    }

    private long startedConversationId(Person actor, Person target) throws Exception {
        String body = startConversation(actor, target).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.parse(body).read("$.id", Long.class);
    }

    private ResultActions send(Person actor, long conversationId, String clientKey, String text) throws Exception {
        return mockMvc.perform(post("/conversations/" + conversationId + "/messages").header("Authorization", tokenOf(actor))
                .contentType(APPLICATION_JSON).content("{\"clientKey\":\"" + clientKey + "\",\"body\":\"" + text + "\"}"));
    }

    private ResultActions markRead(Person actor, long conversationId, long upToNumber) throws Exception {
        return mockMvc.perform(post("/conversations/" + conversationId + "/read").header("Authorization", tokenOf(actor))
                .contentType(APPLICATION_JSON).content("{\"upToNumber\":" + upToNumber + "}"));
    }

    private ResultActions messagesOf(Person actor, long conversationId, long afterNumber) throws Exception {
        return mockMvc.perform(get("/conversations/" + conversationId + "/messages").param("afterNumber", String.valueOf(afterNumber))
                .header("Authorization", tokenOf(actor)));
    }

    private ResultActions unreadCountOf(Person actor) throws Exception {
        return mockMvc.perform(get("/conversations/unread-count").header("Authorization", tokenOf(actor)));
    }

    @Test
    void aDirectorStartsAConversationWithAnyStudentAndStartingAgainReturnsTheSameOne() throws Exception {
        Person unrelatedStudent = fixtures.studentPerson();

        startConversation(director, unrelatedStudent).andExpect(status().isCreated())
                .andExpect(jsonPath("$.peerPersonId").value(unrelatedStudent.getId()))
                .andExpect(jsonPath("$.unreadCount").value(0));
        long firstId = startedConversationId(director, unrelatedStudent);
        long secondId = startedConversationId(unrelatedStudent, director);

        assertThat(secondId).isEqualTo(firstId);
        assertThat(jdbc.queryForObject("select count(*) from chat_conversation_participant where conversation_id = ?", Integer.class, firstId)).isEqualTo(2);
    }

    @Test
    void aStudentCannotStartAConversationWithAnotherStudent() throws Exception {
        Person classmate = fixtures.studentPerson();
        fixtures.enroll(classmate, section);

        startConversation(student, classmate).andExpect(status().isUnprocessableEntity());
        startConversation(classmate, student).andExpect(status().isUnprocessableEntity());
        assertThat(jdbc.queryForObject("select count(*) from chat_conversation", Integer.class)).isZero();
    }

    @Test
    void aStudentCannotStartAConversationWithAStaffMemberWhoDoesNotServeThem() throws Exception {
        Person strangerTeacher = fixtures.teacherWithoutSections();
        Person administrative = fixtures.personWithRole("ADMINISTRATIVO");

        startConversation(student, strangerTeacher).andExpect(status().isUnprocessableEntity());
        startConversation(student, administrative).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aTeacherStartsAConversationOnlyWithStudentsOfTheirSections() throws Exception {
        Person studentOfAnotherSection = fixtures.studentPerson();
        fixtures.enroll(studentOfAnotherSection, fixtures.activeSection());

        startConversation(teacher, student).andExpect(status().isCreated());
        startConversation(teacher, studentOfAnotherSection).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aPreceptorStartsAConversationWithStudentsOfTheirSections() throws Exception {
        Person preceptor = fixtures.preceptorOf(section);
        Person studentOfAnotherSection = fixtures.studentPerson();
        fixtures.enroll(studentOfAnotherSection, fixtures.activeSection());

        startConversation(preceptor, student).andExpect(status().isCreated());
        startConversation(preceptor, studentOfAnotherSection).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void aStudentStartsAConversationWithTheirTeacherUnlessTheInstituteOnlyAllowsReplies() throws Exception {
        startConversation(student, teacher).andExpect(status().isCreated());
        Person otherStudent = fixtures.studentPerson();
        fixtures.enroll(otherStudent, section);
        jdbc.update("update chat_setting set students_can_start_conversations = false");
        entityManager.clear();

        startConversation(otherStudent, teacher).andExpect(status().isUnprocessableEntity());
        startConversation(student, teacher).andExpect(status().isOk());
    }

    @Test
    void aStaffMemberCannotStartAConversationWithAnotherStaffMemberOrThemselves() throws Exception {
        startConversation(director, teacher).andExpect(status().isUnprocessableEntity());
        startConversation(director, director).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void sendingNumbersMessagesFromOneAndARepeatedClientKeyReturnsTheSameMessageWithoutDuplicating() throws Exception {
        long conversationId = startedConversationId(teacher, student);

        send(teacher, conversationId, "key-1", "Hola").andExpect(status().isCreated()).andExpect(jsonPath("$.number").value(1))
                .andExpect(jsonPath("$.senderPersonId").value(teacher.getId()));
        send(teacher, conversationId, "key-2", "Segundo").andExpect(status().isCreated()).andExpect(jsonPath("$.number").value(2));
        send(teacher, conversationId, "key-1", "Hola").andExpect(status().isOk()).andExpect(jsonPath("$.number").value(1));

        assertThat(jdbc.queryForObject("select count(*) from chat_message where conversation_id = ?", Integer.class, conversationId)).isEqualTo(2);
    }

    @Test
    void theSameClientKeyFromTheOtherParticipantIsAnotherMessage() throws Exception {
        long conversationId = startedConversationId(teacher, student);

        send(teacher, conversationId, "same-key", "Hola").andExpect(status().isCreated()).andExpect(jsonPath("$.number").value(1));
        send(student, conversationId, "same-key", "Hola, profe").andExpect(status().isCreated()).andExpect(jsonPath("$.number").value(2));
    }

    @Test
    void pollingReturnsOnlyTheMessagesAfterTheGivenNumberInOrder() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");
        send(student, conversationId, "b", "Dos");
        send(teacher, conversationId, "c", "Tres");

        messagesOf(student, conversationId, 1).andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].number").value(2))
                .andExpect(jsonPath("$.content[1].number").value(3))
                .andExpect(jsonPath("$.lastNumber").value(3));
        messagesOf(student, conversationId, 3).andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void theRecipientSeesTheUnreadCounterAndReadingItDropsTheCounterForEveryTab() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");
        send(teacher, conversationId, "b", "Dos");

        unreadCountOf(student).andExpect(jsonPath("$.unreadCount").value(2));
        unreadCountOf(teacher).andExpect(jsonPath("$.unreadCount").value(0));
        markRead(student, conversationId, 2).andExpect(status().isOk()).andExpect(jsonPath("$.unreadCount").value(0));

        unreadCountOf(student).andExpect(jsonPath("$.unreadCount").value(0));
        mockMvc.perform(get("/conversations").header("Authorization", tokenOf(student)))
                .andExpect(jsonPath("$.content[0].unreadCount").value(0));
    }

    @Test
    void theConversationListShowsThePeerTheLastMessageAndTheUnreadCount() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");
        send(teacher, conversationId, "b", "Último");

        mockMvc.perform(get("/conversations").header("Authorization", tokenOf(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(conversationId))
                .andExpect(jsonPath("$.content[0].peerPersonId").value(teacher.getId()))
                .andExpect(jsonPath("$.content[0].lastMessage.body").value("Último"))
                .andExpect(jsonPath("$.content[0].unreadCount").value(2))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void readingMarksTheSendersMessagesAsReadWithADateAndOnlyUpToTheGivenNumber() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");
        send(teacher, conversationId, "b", "Dos");
        markRead(student, conversationId, 1).andExpect(jsonPath("$.unreadCount").value(1));

        messagesOf(teacher, conversationId, 0).andExpect(jsonPath("$.content[0].readAt").isNotEmpty())
                .andExpect(jsonPath("$.content[1].readAt").doesNotExist())
                .andExpect(jsonPath("$.readByPeerUpToNumber").value(1));
    }

    @Test
    void markingYourOwnMessagesAsReadChangesNothing() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");

        markRead(teacher, conversationId, 1).andExpect(jsonPath("$.unreadCount").value(0));

        unreadCountOf(student).andExpect(jsonPath("$.unreadCount").value(1));
    }

    @Test
    void aPersonOutsideTheConversationGetsNotFoundOnEveryOperation() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");
        Person outsider = fixtures.studentPerson();

        messagesOf(outsider, conversationId, 0).andExpect(status().isNotFound());
        send(outsider, conversationId, "x", "Intruso").andExpect(status().isNotFound());
        markRead(outsider, conversationId, 1).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from chat_message where conversation_id = ?", Integer.class, conversationId)).isEqualTo(1);
    }

    @Test
    void blankOrOversizedMessagesAreRejected() throws Exception {
        long conversationId = startedConversationId(teacher, student);

        send(teacher, conversationId, "a", "   ").andExpect(status().isBadRequest());
        send(teacher, conversationId, "b", "x".repeat(4001)).andExpect(status().isBadRequest());
        send(teacher, conversationId, "c".repeat(65), "Hola").andExpect(status().isBadRequest());
        send(teacher, conversationId, "d", "x".repeat(4000)).andExpect(status().isCreated());
    }

    @Test
    void aDirectorReadsAForeignConversationOnlyWithAReasonAndEachReadIsRecorded() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");

        mockMvc.perform(post("/conversations/" + conversationId + "/reviews").header("Authorization", tokenOf(director))
                        .contentType(APPLICATION_JSON).content("{\"reason\":\"Reclamo de la familia por trato\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].body").value("Uno"));
        mockMvc.perform(post("/conversations/" + conversationId + "/reviews").header("Authorization", tokenOf(director))
                        .contentType(APPLICATION_JSON).content("{\"reason\":\"Segundo control del mismo reclamo\"}"))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForList("select reason from chat_conversation_review where conversation_id = ? and reviewer_person_id = ? order by id",
                String.class, conversationId, director.getId()))
                .containsExactly("Reclamo de la familia por trato", "Segundo control del mismo reclamo");
    }

    @Test
    void reviewingWithoutAnAcceptableReasonOrWithoutThePermissionRevealsNothingAndRecordsNothing() throws Exception {
        long conversationId = startedConversationId(teacher, student);
        send(teacher, conversationId, "a", "Uno");

        mockMvc.perform(post("/conversations/" + conversationId + "/reviews").header("Authorization", tokenOf(director))
                .contentType(APPLICATION_JSON).content("{\"reason\":\"corto\"}")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/conversations/" + conversationId + "/reviews").header("Authorization", tokenOf(teacher))
                .contentType(APPLICATION_JSON).content("{\"reason\":\"Motivo suficientemente largo\"}")).andExpect(status().isForbidden());
        mockMvc.perform(post("/conversations/" + conversationId + "/reviews").header("Authorization", tokenOf(student))
                .contentType(APPLICATION_JSON).content("{\"reason\":\"Motivo suficientemente largo\"}")).andExpect(status().isForbidden());
        mockMvc.perform(post("/conversations/987654321/reviews").header("Authorization", tokenOf(director))
                .contentType(APPLICATION_JSON).content("{\"reason\":\"Motivo suficientemente largo\"}")).andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject("select count(*) from chat_conversation_review", Integer.class)).isZero();
    }
}
