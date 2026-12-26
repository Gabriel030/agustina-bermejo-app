package com.red_escuela.backend.chat;

import com.red_escuela.backend.chat.service.SendMessageTransaction;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class SendChatMessageConcurrencyIT extends AbstractIntegrationTest {

    private static final int CONTENDERS = 8;

    @Autowired
    private SendMessageTransaction sendMessageTransaction;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JdbcTemplate jdbc;

    private Long senderId;
    private long conversationId;

    @BeforeEach
    void seedAConversation() {
        ChatTestFixtures fixtures = new ChatTestFixtures(entityManager, roleRepository);
        Person[] people = transactions.execute(status -> new Person[]{fixtures.personWithRole("DIRECTOR"), fixtures.studentPerson()});
        senderId = people[0].getId();
        Long recipientId = people[1].getId();
        conversationId = jdbc.queryForObject("insert into chat_conversation (direct_pair_key, last_message_number, last_activity_at, created_by_person_id, created_at) "
                + "values (?, 0, now(), ?, now()) returning id", Long.class, senderId + ":" + recipientId, senderId);
        jdbc.update("insert into chat_conversation_participant (conversation_id, person_id, joined_at) values (?, ?, now()), (?, ?, now())",
                conversationId, senderId, conversationId, recipientId);
    }

    @AfterEach
    void cleanChatTables() {
        jdbc.update("delete from chat_message");
        jdbc.update("delete from chat_conversation_participant");
        jdbc.update("delete from chat_conversation");
    }

    @Test
    void theSameMessageSentManyTimesAtOnceIsStoredOnce() throws Exception {
        List<Callable<Long>> contenders = new ArrayList<>();
        for (int attempt = 0; attempt < CONTENDERS; attempt++) {
            contenders.add(ConcurrentRace.asActor(senderId, () -> sendMessageTransaction.sendMessage(conversationId, senderId, "retry-key", "Hola").message().id()));
        }

        List<Outcome<Long>> outcomes = ConcurrentRace.run(contenders);

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(outcomes.stream().map(Outcome::value).distinct()).hasSize(1);
        assertThat(jdbc.queryForObject("select count(*) from chat_message where conversation_id = ?", Integer.class, conversationId)).isEqualTo(1);
    }

    @Test
    void differentMessagesSentAtOnceGetConsecutiveNumbersWithoutGapsOrRepeats() throws Exception {
        List<Callable<Long>> contenders = new ArrayList<>();
        for (int attempt = 0; attempt < CONTENDERS; attempt++) {
            String clientKey = "key-" + attempt;
            contenders.add(ConcurrentRace.asActor(senderId, () -> sendMessageTransaction.sendMessage(conversationId, senderId, clientKey, "Mensaje").message().number()));
        }

        List<Outcome<Long>> outcomes = ConcurrentRace.run(contenders);

        assertThat(outcomes).allMatch(Outcome::succeeded);
        List<Long> numbers = jdbc.queryForList("select message_number from chat_message where conversation_id = ? order by message_number", Long.class, conversationId);
        assertThat(numbers).containsExactly(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L);
        assertThat(jdbc.queryForObject("select last_message_number from chat_conversation where id = ?", Long.class, conversationId)).isEqualTo(8L);
    }
}
