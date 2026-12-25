package com.red_escuela.backend.chat;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class ChatModuleSwitchIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    private String directorToken;
    private Long directorId;
    private Long studentId;
    private long conversationId;

    @BeforeEach
    void seedAConversation() {
        ChatTestFixtures fixtures = new ChatTestFixtures(entityManager, roleRepository);
        Person[] people = transactions.execute(status -> new Person[]{fixtures.personWithRole("DIRECTOR"), fixtures.studentPerson()});
        directorId = people[0].getId();
        studentId = people[1].getId();
        directorToken = "Bearer " + jwtService.generateAccessToken(people[0]);
        conversationId = jdbc.queryForObject("insert into chat_conversation (direct_pair_key, last_message_number, last_activity_at, created_by_person_id, created_at) "
                + "values (?, 1, now(), ?, now()) returning id", Long.class, directorId + ":" + studentId, directorId);
        jdbc.update("insert into chat_conversation_participant (conversation_id, person_id, joined_at) values (?, ?, now()), (?, ?, now())",
                conversationId, directorId, conversationId, studentId);
        jdbc.update("insert into chat_message (conversation_id, message_number, sender_person_id, client_key, body, sent_at) values (?, 1, ?, 'k', 'Hola', now())",
                conversationId, directorId);
    }

    @AfterEach
    void restoreChatState() {
        jdbc.update("delete from chat_conversation_review");
        jdbc.update("delete from chat_message");
        jdbc.update("delete from chat_conversation_participant");
        jdbc.update("delete from chat_conversation");
        switchChat(true);
    }

    private void switchChat(boolean enabled) {
        jdbc.update("update platform_feature set enabled = ? where code = 'CHAT'", enabled);
        snapshotHolder.refresh();
    }

    @Test
    void chatIsSeededAsEnabled() {
        Boolean enabled = jdbc.queryForObject("select enabled from platform_feature where code = 'CHAT'", Boolean.class);

        assertThat(enabled).isTrue();
    }

    @Test
    void withTheModuleOnTheConversationsAnswer() throws Exception {
        mockMvc.perform(get("/conversations").header("Authorization", directorToken)).andExpect(status().isOk());
    }

    @Test
    void withTheModuleOffEveryConversationEndpointAnswersNotFoundAndNoMessageIsTouched() throws Exception {
        switchChat(false);

        mockMvc.perform(get("/conversations").header("Authorization", directorToken)).andExpect(status().isNotFound());
        mockMvc.perform(get("/conversations/unread-count").header("Authorization", directorToken)).andExpect(status().isNotFound());
        mockMvc.perform(get("/conversations/" + conversationId + "/messages").header("Authorization", directorToken)).andExpect(status().isNotFound());
        mockMvc.perform(post("/conversations/" + conversationId + "/messages").header("Authorization", directorToken)
                .contentType(APPLICATION_JSON).content("{\"clientKey\":\"x\",\"body\":\"Hola\"}")).andExpect(status().isNotFound());
        mockMvc.perform(post("/conversations/" + conversationId + "/read").header("Authorization", directorToken)
                .contentType(APPLICATION_JSON).content("{\"upToNumber\":1}")).andExpect(status().isNotFound());
        mockMvc.perform(post("/conversations").header("Authorization", directorToken)
                .contentType(APPLICATION_JSON).content("{\"participantPersonId\":" + studentId + "}")).andExpect(status().isNotFound());
        mockMvc.perform(post("/conversations/" + conversationId + "/reviews").header("Authorization", directorToken)
                .contentType(APPLICATION_JSON).content("{\"reason\":\"Motivo suficientemente largo\"}")).andExpect(status().isNotFound());

        assertThat(jdbc.queryForObject("select count(*) from chat_message", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from chat_message where read_at is not null", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from chat_conversation_review", Integer.class)).isZero();
    }

    @Test
    void turningTheModuleOnAgainBringsBackThePreviousConversations() throws Exception {
        switchChat(false);
        switchChat(true);

        mockMvc.perform(get("/conversations").header("Authorization", directorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(conversationId))
                .andExpect(jsonPath("$.content[0].lastMessage.body").value("Hola"));
    }

    @Test
    void myModulesReportsTheChatSwitch() throws Exception {
        mockMvc.perform(get("/me/modules").header("Authorization", directorToken)).andExpect(jsonPath("$.chat.enabled").value(true));

        switchChat(false);

        mockMvc.perform(get("/me/modules").header("Authorization", directorToken)).andExpect(jsonPath("$.chat.enabled").value(false));
    }
}
