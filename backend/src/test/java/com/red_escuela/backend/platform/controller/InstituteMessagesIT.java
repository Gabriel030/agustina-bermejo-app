package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.platform.TestNoteMessageHandlerConfiguration;
import com.red_escuela.backend.platform.specialist.InstituteCredentialHasher;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
@Import(TestNoteMessageHandlerConfiguration.class)
class InstituteMessagesIT extends AbstractIntegrationTest {

    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final String NORTH_CREDENTIAL = "ic_north-credential";
    private static final String SOUTH_CREDENTIAL = "ic_south-credential";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private InstituteCredentialHasher credentialHasher;

    private Long northId;
    private Long southId;

    @BeforeEach
    void registerTwoInstitutes() {
        Long personId = transactions.execute(status -> persistPerson().getId());
        northId = registerInstitute("Instituto Norte", personId, NORTH_CREDENTIAL);
        southId = registerInstitute("Instituto Sur", personId, SOUTH_CREDENTIAL);
    }

    @AfterEach
    void clearRegistry() {
        jdbc.update("delete from platform_inbound_message");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void acceptedMessageIsStoredAsNewUnderTheAuthenticatedInstituteIgnoringWhatThePayloadClaims() throws Exception {
        UUID messageId = UUID.randomUUID();

        send(NORTH_CREDENTIAL, messageBody(messageId, "TEST_NOTE", "{\"text\":\"hola\",\"instituteId\":" + southId + ",\"extra\":\"descartado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.length()").value(1))
                .andExpect(jsonPath("$.results[0].messageId").value(messageId.toString()))
                .andExpect(jsonPath("$.results[0].status").value("ACCEPTED"))
                .andExpect(jsonPath("$.results[0].reason").doesNotExist());

        assertThat(jdbc.queryForObject("select institute_id from platform_inbound_message where message_id = ?", Long.class, messageId)).isEqualTo(northId);
        assertThat(jdbc.queryForObject("select status from platform_inbound_message where message_id = ?", String.class, messageId)).isEqualTo("NEW");
        assertThat(jdbc.queryForObject("select payload::text from platform_inbound_message where message_id = ?", String.class, messageId)).isEqualTo("{\"text\": \"hola\"}");
        assertThat(jdbc.queryForObject("select type from platform_inbound_message where message_id = ?", String.class, messageId)).isEqualTo("TEST_NOTE");
    }

    @Test
    void duplicateMessageIsAcknowledgedWithoutSavingAgain() throws Exception {
        UUID messageId = UUID.randomUUID();
        send(NORTH_CREDENTIAL, messageBody(messageId, "TEST_NOTE", "{\"text\":\"hola\"}")).andExpect(status().isOk());

        send(NORTH_CREDENTIAL, messageBody(messageId, "TEST_NOTE", "{\"text\":\"hola\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("DUPLICATE"));

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isEqualTo(1L);
    }

    @Test
    void sameMessageIdFromAnotherInstituteIsAcceptedAsADifferentMessage() throws Exception {
        UUID messageId = UUID.randomUUID();
        send(NORTH_CREDENTIAL, messageBody(messageId, "TEST_NOTE", "{\"text\":\"hola\"}")).andExpect(status().isOk());

        send(SOUTH_CREDENTIAL, messageBody(messageId, "TEST_NOTE", "{\"text\":\"hola\"}"))
                .andExpect(jsonPath("$.results[0].status").value("ACCEPTED"));

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isEqualTo(2L);
    }

    @Test
    void unknownTypeIsRejectedAndNothingIsStored() throws Exception {
        send(NORTH_CREDENTIAL, messageBody(UUID.randomUUID(), "FROM_THE_FUTURE", "{\"text\":\"hola\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.results[0].reason").value("UNKNOWN_TYPE"));

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isZero();
    }

    @Test
    void payloadOverSixtyFourKilobytesIsRejectedAsTooLarge() throws Exception {
        String bigText = "a".repeat(64 * 1024);

        send(NORTH_CREDENTIAL, messageBody(UUID.randomUUID(), "TEST_NOTE", "{\"text\":\"" + bigText + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.results[0].reason").value("TOO_LARGE"));

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isZero();
    }

    @Test
    void payloadTheHandlerDoesNotUnderstandIsRejectedAsInvalidSchema() throws Exception {
        send(NORTH_CREDENTIAL, messageBody(UUID.randomUUID(), "TEST_NOTE", "{\"unexpected\":1}"))
                .andExpect(jsonPath("$.results[0].status").value("REJECTED"))
                .andExpect(jsonPath("$.results[0].reason").value("INVALID_SCHEMA"));
    }

    @Test
    void mixedBatchAnswersOneResultPerMessageInOrderAndSavesOnlyTheAcceptedOnes() throws Exception {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        String body = "{\"messages\":[" + messageJson(first, "TEST_NOTE", "{\"text\":\"uno\"}") + "," + messageJson(second, "NOPE", "{}") + "," + messageJson(third, "TEST_NOTE", "{\"text\":\"tres\"}") + "]}";

        send(NORTH_CREDENTIAL, body)
                .andExpect(jsonPath("$.results[0].messageId").value(first.toString()))
                .andExpect(jsonPath("$.results[0].status").value("ACCEPTED"))
                .andExpect(jsonPath("$.results[1].messageId").value(second.toString()))
                .andExpect(jsonPath("$.results[1].status").value("REJECTED"))
                .andExpect(jsonPath("$.results[2].messageId").value(third.toString()))
                .andExpect(jsonPath("$.results[2].status").value("ACCEPTED"));

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isEqualTo(2L);
    }

    @Test
    void exactlyTwentyMessagesAreAcceptedInOneRequest() throws Exception {
        send(NORTH_CREDENTIAL, batchOf(20)).andExpect(status().isOk()).andExpect(jsonPath("$.results.length()").value(20));

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isEqualTo(20L);
    }

    @Test
    void moreThanTwentyMessagesInOneRequestAreRejectedWholesale() throws Exception {
        send(NORTH_CREDENTIAL, batchOf(21)).andExpect(status().isBadRequest());

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isZero();
    }

    @Test
    void requestOverFiveHundredTwelveKilobytesIsRejectedBeforeReadingIt() throws Exception {
        String body = "{\"messages\":[" + messageJson(UUID.randomUUID(), "TEST_NOTE", "{\"text\":\"" + "a".repeat(513 * 1024) + "\"}") + "]}";

        send(NORTH_CREDENTIAL, body).andExpect(status().isPayloadTooLarge());

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isZero();
    }

    @Test
    void missingOrWrongCredentialIsRejectedAndStoresNothing() throws Exception {
        String body = messageBody(UUID.randomUUID(), "TEST_NOTE", "{\"text\":\"hola\"}");

        mockMvc.perform(post("/platform-sync/messages").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        send("ic_not-a-real-credential", body).andExpect(status().isUnauthorized());

        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message", Long.class)).isZero();
    }

    @Test
    void messageWithoutIdentifierIsABadRequest() throws Exception {
        send(NORTH_CREDENTIAL, "{\"messages\":[{\"type\":\"TEST_NOTE\",\"schemaVersion\":1,\"createdAt\":\"2026-12-21T14:05:00\",\"payload\":{\"text\":\"x\"}}]}")
                .andExpect(status().isBadRequest());
    }

    private ResultActions send(String credential, String body) throws Exception {
        return mockMvc.perform(post("/platform-sync/messages").header(CREDENTIAL_HEADER, credential).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String messageJson(UUID messageId, String type, String payload) {
        return "{\"messageId\":\"" + messageId + "\",\"type\":\"" + type + "\",\"schemaVersion\":1,\"createdAt\":\"2026-12-21T14:05:00\",\"payload\":" + payload + "}";
    }

    private static String messageBody(UUID messageId, String type, String payload) {
        return "{\"messages\":[" + messageJson(messageId, type, payload) + "]}";
    }

    private static String batchOf(int count) {
        String messages = IntStream.range(0, count)
                .mapToObj(index -> messageJson(UUID.randomUUID(), "TEST_NOTE", "{\"text\":\"n" + index + "\"}"))
                .collect(Collectors.joining(","));
        return "{\"messages\":[" + messages + "]}";
    }

    private Long registerInstitute(String name, Long personId, String credential) {
        Long instituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values (?, ?, ?, ?) returning id",
                Long.class, name, "https://" + name.hashCode() + ".example.org", LocalDateTime.now(), personId);
        jdbc.update("insert into platform_institute_credential (institute_id, token_hash, created_at, created_by_id) values (?, ?, ?, ?)",
                instituteId, credentialHasher.hash(credential), LocalDateTime.now(), personId);
        return instituteId;
    }

    private Person persistPerson() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername("messages." + suffix);
        person.setEmail("messages." + suffix + "@example.com");
        person.setName("Paula");
        person.setLastname("Plataforma");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}
