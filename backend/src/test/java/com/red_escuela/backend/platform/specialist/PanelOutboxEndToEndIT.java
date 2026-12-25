package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.platform.TestNoteMessageHandlerConfiguration;
import com.red_escuela.backend.platform.model.OutboxStatus;
import com.red_escuela.backend.platform.api.PlatformOutbox;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.platform.panel.enabled=true",
        "app.platform.panel-client.enabled=true",
        "app.platform.panel-client.credential=ic_outbox-credential",
        "app.platform.panel-client.tick=PT1H",
        "app.platform.panel-client.initial-delay=PT1H"})
@Import(TestNoteMessageHandlerConfiguration.class)
class PanelOutboxEndToEndIT extends AbstractIntegrationTest {

    private static final int PORT = freePort();
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    @DynamicPropertySource
    static void panelOverItself(DynamicPropertyRegistry registry) {
        registry.add("server.port", () -> PORT);
        registry.add("app.platform.panel-client.url", () -> "http://127.0.0.1:" + PORT);
    }

    @Autowired
    private PlatformOutbox outbox;

    @Autowired
    private PanelOutboxSender sender;

    @Autowired
    private InstituteCredentialHasher credentialHasher;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MeterRegistry meterRegistry;

    private Long instituteId;
    private Long personId;

    @BeforeEach
    void registerTheInstituteInThePanel() {
        personId = transactions.execute(status -> persistPerson().getId());
        instituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values (?, ?, ?, ?) returning id",
                Long.class, "Instituto de prueba", "https://prueba.example.org", LocalDateTime.now(), personId);
        jdbc.update("insert into platform_institute_credential (institute_id, token_hash, created_at, created_by_id) values (?, ?, ?, ?)",
                instituteId, credentialHasher.hash("ic_outbox-credential"), LocalDateTime.now(), personId);
    }

    @AfterEach
    void restoreState() {
        jdbc.update("delete from platform_outbound_message");
        jdbc.update("delete from platform_inbound_message");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void enqueuedMessageTravelsToTheCenterAndIsMarkedAsSent() {
        UUID messageId = enqueueNote("hola desde la instancia");
        assertThat(outbox.statusOf(messageId)).contains(OutboxStatus.PENDING);

        sender.sendDueMessages();

        assertThat(outbox.statusOf(messageId)).contains(OutboxStatus.SENT);
        assertThat(jdbc.queryForObject("select sent_at is not null from platform_outbound_message where message_id = ?", Boolean.class, messageId)).isTrue();
        assertThat(jdbc.queryForObject("select institute_id from platform_inbound_message where message_id = ?", Long.class, messageId)).isEqualTo(instituteId);
        assertThat(jdbc.queryForObject("select status from platform_inbound_message where message_id = ?", String.class, messageId)).isEqualTo("NEW");
        assertThat(jdbc.queryForObject("select payload->>'text' from platform_inbound_message where message_id = ?", String.class, messageId)).isEqualTo("hola desde la instancia");
    }

    @Test
    void messageAlreadyDeliveredByAnEarlierAttemptIsMarkedAsSentWithoutDuplicatingItInTheCenter() {
        UUID messageId = enqueueNote("una sola vez");
        sender.sendDueMessages();
        jdbc.update("update platform_outbound_message set sent_at = null where message_id = ?", messageId);

        sender.sendDueMessages();

        assertThat(outbox.statusOf(messageId)).contains(OutboxStatus.SENT);
        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isEqualTo(1L);
    }

    @Test
    void messageTheCenterRejectsIsMarkedRejectedAndNeverSentAgain() {
        UUID messageId = enqueue("FROM_THE_FUTURE", MAPPER.createObjectNode().put("text", "x"));

        sender.sendDueMessages();
        sender.sendDueMessages();

        assertThat(outbox.statusOf(messageId)).contains(OutboxStatus.REJECTED);
        assertThat(jdbc.queryForObject("select last_error from platform_outbound_message where message_id = ?", String.class, messageId)).isEqualTo("REJECTED:UNKNOWN_TYPE");
        assertThat(jdbc.queryForObject("select sent_at from platform_outbound_message where message_id = ?", java.sql.Timestamp.class, messageId)).isNull();
        assertThat(jdbc.queryForObject("select attempts from platform_outbound_message where message_id = ?", Integer.class, messageId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isZero();
    }

    @Test
    void failedDeliveryKeepsTheMessagePendingAndSchedulesTheRetryWithBackoff() {
        UUID messageId = enqueueNote("sin credencial valida");
        jdbc.update("delete from platform_institute_credential");
        LocalDateTime before = LocalDateTime.now();

        sender.sendDueMessages();

        assertThat(outbox.statusOf(messageId)).contains(OutboxStatus.PENDING);
        assertThat(jdbc.queryForObject("select attempts from platform_outbound_message where message_id = ?", Integer.class, messageId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select last_error from platform_outbound_message where message_id = ?", String.class, messageId)).isNotBlank();
        LocalDateTime nextAttemptAt = jdbc.queryForObject("select next_attempt_at from platform_outbound_message where message_id = ?", LocalDateTime.class, messageId);
        assertThat(nextAttemptAt).isAfter(before.plusSeconds(50)).isBefore(before.plusMinutes(2));
    }

    @Test
    void messageWhoseRetryIsNotDueYetIsNotSent() {
        UUID messageId = enqueueNote("todavia no");
        jdbc.update("update platform_outbound_message set next_attempt_at = now() + interval '1 hour' where message_id = ?", messageId);

        sender.sendDueMessages();

        assertThat(outbox.statusOf(messageId)).contains(OutboxStatus.PENDING);
        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isZero();
    }

    @Test
    void oneTickSendsAtMostTwentyMessages() {
        for (int index = 0; index < 25; index++) {
            enqueueNote("mensaje " + index);
        }

        sender.sendDueMessages();

        assertThat(jdbc.queryForObject("select count(*) from platform_outbound_message where sent_at is not null", Long.class)).isEqualTo(20L);
        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isEqualTo(20L);
    }

    @Test
    void enqueueJoinsTheCallerTransactionSoARollbackLeavesNoMessage() {
        try {
            transactions.executeWithoutResult(status -> {
                enqueueNote("se pierde con el rollback");
                throw new IllegalStateException("falla del caso de uso");
            });
        } catch (IllegalStateException expected) {
            assertThat(expected).hasMessage("falla del caso de uso");
        }

        assertThat(jdbc.queryForObject("select count(*) from platform_outbound_message", Long.class)).isZero();
    }

    @Test
    void enqueueOutsideATransactionIsRefusedSoNoMessageCanBeLostBetweenSavingAndSending() {
        assertThatThrownBy(() -> outbox.enqueue("TEST_NOTE", 1, MAPPER.createObjectNode().put("text", "sin transaccion")))
                .isInstanceOf(IllegalTransactionStateException.class);

        assertThat(jdbc.queryForObject("select count(*) from platform_outbound_message", Long.class)).isZero();
    }

    @Test
    void backlogGaugesReportPendingMessagesAndExcludeSentAndRejectedOnes() {
        enqueueNote("pendiente");
        enqueueNote("pendiente");
        UUID sent = enqueueNote("enviado");
        UUID rejected = enqueue("FROM_THE_FUTURE", MAPPER.createObjectNode());
        jdbc.update("update platform_outbound_message set sent_at = now() where message_id = ?", sent);
        jdbc.update("update platform_outbound_message set last_error = 'REJECTED:UNKNOWN_TYPE' where message_id = ?", rejected);
        jdbc.update("update platform_outbound_message set created_at = now() - interval '2 hours' where message_id <> ? and message_id <> ?", sent, rejected);

        double pending = meterRegistry.get("platform.outbox.backlog").tag("measure", "pending_messages").gauge().value();
        double oldestSeconds = meterRegistry.get("platform.outbox.backlog").tag("measure", "oldest_pending_seconds").gauge().value();

        assertThat(pending).isEqualTo(2.0);
        assertThat(oldestSeconds).isBetween(7100.0, 7400.0);
    }

    private UUID enqueueNote(String text) {
        return enqueue("TEST_NOTE", MAPPER.createObjectNode().put("text", text));
    }

    private UUID enqueue(String type, JsonNode payload) {
        return transactions.execute(status -> outbox.enqueue(type, 1, payload));
    }

    private Person persistPerson() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername("outbox." + suffix);
        person.setEmail("outbox." + suffix + "@example.com");
        person.setName("Paula");
        person.setLastname("Plataforma");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
