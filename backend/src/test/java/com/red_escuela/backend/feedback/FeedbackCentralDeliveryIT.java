package com.red_escuela.backend.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.feedback.specialist.FeedbackAttachmentUploadJob;
import com.red_escuela.backend.feedback.specialist.FeedbackSettings;
import com.red_escuela.backend.platform.api.PlatformOutbox;
import com.red_escuela.backend.platform.model.OutboxStatus;
import com.red_escuela.backend.platform.specialist.InstituteCredentialHasher;
import com.red_escuela.backend.platform.specialist.PanelOutboxSender;
import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.platform.panel.enabled=true",
        "app.platform.panel-client.enabled=true",
        "app.platform.panel-client.credential=ic_feedback-credential",
        "app.platform.panel-client.tick=PT1H",
        "app.platform.panel-client.initial-delay=PT1H",
        "app.feedback.upload-tick=PT1H",
        "app.rate-limit.feedback-ingest.capacity=2"})
class FeedbackCentralDeliveryIT extends AbstractIntegrationTest {

    private static final int PORT = freePort();
    private static final JsonMapper MAPPER = JsonMapper.builder().build();
    private static final String CREDENTIAL = "ic_feedback-credential";
    private static final String CREDENTIAL_HEADER = "X-Institute-Credential";
    private static final String SHA_HEADER = "X-Content-Sha256";
    private static final String TITLE = "No puedo cargar la nota";
    private static final String DETAIL = "Al tocar Guardar se queda cargando.";

    @DynamicPropertySource
    static void panelOverItself(DynamicPropertyRegistry registry) {
        registry.add("server.port", () -> PORT);
        registry.add("app.platform.panel-client.url", () -> "http://127.0.0.1:" + PORT);
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate transactions;
    @Autowired private PreceptorTestFactory people;
    @Autowired private FeedbackSettings feedbackSettings;
    @Autowired private PlatformOutbox outbox;
    @Autowired private PanelOutboxSender sender;
    @Autowired private FeedbackAttachmentUploadJob uploadJob;
    @Autowired private InstituteCredentialHasher credentialHasher;
    @Value("${app.uploads.directory}") private String uploadsDirectory;

    private Long teacherId;
    private Long instituteId;

    @BeforeEach
    void registerTheInstituteAndATeacher() {
        feedbackSettings.setEnabled(true);
        teacherId = people.createPersonWithRole("DOCENTE");
        instituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values (?, ?, ?, ?) returning id",
                Long.class, "Instituto de prueba", "https://prueba.example.org", LocalDateTime.now(), teacherId);
        jdbc.update("insert into platform_institute_credential (institute_id, token_hash, created_at, created_by_id) values (?, ?, ?, ?)",
                instituteId, credentialHasher.hash(CREDENTIAL), LocalDateTime.now(), teacherId);
    }

    @AfterEach
    void restoreState() {
        SecurityContextHolder.clearContext();
        feedbackSettings.setEnabled(false);
        jdbc.update("delete from feedback_submission");
        jdbc.update("delete from platform_feedback");
        jdbc.update("delete from platform_outbound_message");
        jdbc.update("delete from platform_inbound_message");
        jdbc.update("delete from platform_institute_credential");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void submissionIsEnqueuedInSameTransactionAsSavingIt() throws Exception {
        byte[] png = pngOfSize(2048);

        submit(validMeta(TITLE, DETAIL), List.of(image("captura.png", png))).andExpect(status().isCreated());

        UUID submissionMessageId = jdbc.queryForObject("select outbox_message_id from feedback_submission", UUID.class);
        assertThat(count("platform_outbound_message")).isEqualTo(1);
        assertThat(jdbc.queryForObject("select message_id from platform_outbound_message", UUID.class)).isEqualTo(submissionMessageId);
        assertThat(jdbc.queryForObject("select type from platform_outbound_message", String.class)).isEqualTo("FEEDBACK");
        JsonNode payload = MAPPER.readTree(jdbc.queryForObject("select payload::text from platform_outbound_message", String.class));
        assertThat(payload.get("title").asString()).isEqualTo(TITLE);
        assertThat(payload.get("detail").asString()).isEqualTo(DETAIL);
        assertThat(payload.get("activeRole").asString()).isEqualTo("docente");
        assertThat(payload.get("aboutScreen").asBoolean()).isTrue();
        assertThat(payload.get("screenPattern").asString()).isEqualTo("/docente/comisiones/:id/notas");
        assertThat(payload.get("appVersion").asString()).isEqualTo("53.0.1");
        assertThat(payload.get("clientContext").has("appVersion")).isFalse();
        assertThat(payload.get("recentErrors")).hasSize(1);
        assertThat(payload.get("attachments").get(0).get("position").asInt()).isEqualTo(1);
        assertThat(payload.get("attachments").get(0).get("contentType").asString()).isEqualTo("image/png");
        assertThat(payload.get("attachments").get(0).get("sizeBytes").asInt()).isEqualTo(png.length);
        assertThat(payload.get("attachments").get(0).get("sha256").asString()).isEqualTo(sha256Of(png));
        assertThat(payload.has("environment")).isFalse();
        assertThat(payload.has("instituteId")).isFalse();
    }

    @Test
    void identicalSubmissionDoesNotEnqueueASecondMessageAndInvalidOneEnqueuesNone() throws Exception {
        submit(validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());
        submit(validMeta(TITLE, DETAIL), List.of()).andExpect(status().isOk());
        submit(validMeta("ab", DETAIL), List.of()).andExpect(status().isBadRequest());

        assertThat(count("feedback_submission")).isEqualTo(1);
        assertThat(count("platform_outbound_message")).isEqualTo(1);
    }

    @Test
    void reporterNameAndEmailComeFromAuthenticatedUserNotFromBody() throws Exception {
        String metaWithForgedReporter = validMeta(TITLE, DETAIL).replace("{\"title\"", "{\"reporterName\":\"Impostor\",\"reporterEmail\":\"impostor@malo.org\",\"title\"");

        submit(metaWithForgedReporter, List.of()).andExpect(status().isCreated());

        JsonNode payload = MAPPER.readTree(jdbc.queryForObject("select payload::text from platform_outbound_message", String.class));
        Map<String, Object> person = jdbc.queryForMap("select name, last_name, email from person where id = ?", teacherId);
        assertThat(payload.get("reporterName").asString()).isEqualTo(person.get("name") + " " + person.get("last_name"));
        assertThat(payload.get("reporterEmail").asString()).isEqualTo(person.get("email"));
        assertThat(payload.toString()).doesNotContain("Impostor").doesNotContain("impostor@malo.org");
    }

    @Test
    void handlerStoresFeedbackWithInstituteFromCredentialAndEmptiesInboundPayload() throws Exception {
        submit(validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());
        UUID messageId = jdbc.queryForObject("select outbox_message_id from feedback_submission", UUID.class);

        sender.sendDueMessages();

        Map<String, Object> feedback = jdbc.queryForMap("select * from platform_feedback");
        assertThat(feedback.get("institute_id")).isEqualTo(instituteId);
        assertThat(feedback.get("external_id")).isEqualTo(messageId);
        assertThat(feedback.get("title")).isEqualTo(TITLE);
        assertThat(feedback.get("detail")).isEqualTo(DETAIL);
        assertThat(feedback.get("status")).isEqualTo("NEW");
        assertThat(feedback.get("active_role")).isEqualTo("docente");
        assertThat(feedback.get("reporter_email").toString()).endsWith("@example.com");
        assertThat(jdbc.queryForObject("select payload::text from platform_inbound_message where message_id = ?", String.class, messageId)).isEqualTo("{\"movedTo\": \"platform_feedback\"}");
        assertThat(jdbc.queryForObject("select count(*) from platform_inbound_message where payload::text like '%reporterEmail%'", Long.class)).isZero();
    }

    @Test
    void handlerIsIdempotentByMessageId() throws Exception {
        submit(validMeta(TITLE, DETAIL), List.of()).andExpect(status().isCreated());
        sender.sendDueMessages();
        jdbc.update("update platform_outbound_message set sent_at = null");
        jdbc.update("delete from platform_inbound_message");

        sender.sendDueMessages();

        assertThat(count("platform_feedback")).isEqualTo(1);
    }

    @Test
    void handlerRejectsInvalidSchemaAndUnknownContextKeys() {
        ObjectNode unknownContextKey = validPayload(sha256Of(pngOfSize(64)), 64);
        ((ObjectNode) unknownContextKey.get("clientContext")).put("cookies", "sid=1");
        ObjectNode missingTitle = validPayload(sha256Of(pngOfSize(64)), 64);
        missingTitle.remove("title");
        UUID unknownKeyMessage = enqueueFeedback(unknownContextKey);
        UUID missingTitleMessage = enqueueFeedback(missingTitle);

        sender.sendDueMessages();

        assertThat(outbox.statusOf(unknownKeyMessage)).contains(OutboxStatus.REJECTED);
        assertThat(outbox.statusOf(missingTitleMessage)).contains(OutboxStatus.REJECTED);
        assertThat(lastErrorOf(unknownKeyMessage)).isEqualTo("REJECTED:INVALID_SCHEMA");
        assertThat(count("platform_feedback")).isZero();
    }

    @Test
    void handlerIsRateLimitedPerInstitute() {
        UUID first = enqueueFeedback(validPayload(sha256Of(pngOfSize(64)), 64));
        UUID second = enqueueFeedback(validPayload(sha256Of(pngOfSize(64)), 64));
        UUID third = enqueueFeedback(validPayload(sha256Of(pngOfSize(64)), 64));

        sender.sendDueMessages();

        assertThat(outbox.statusOf(first)).contains(OutboxStatus.SENT);
        assertThat(outbox.statusOf(second)).contains(OutboxStatus.SENT);
        assertThat(outbox.statusOf(third)).contains(OutboxStatus.REJECTED);
        assertThat(lastErrorOf(third)).isEqualTo("REJECTED:TOO_LARGE");
        assertThat(count("platform_feedback")).isEqualTo(2);
    }

    @Test
    void handlerLimitDoesNotCountAnotherInstitute() {
        Long otherInstituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values (?, ?, ?, ?) returning id",
                Long.class, "Otro instituto", "https://otro.example.org", LocalDateTime.now(), teacherId);
        jdbc.update("insert into platform_feedback (id, institute_id, external_id, active_role, reporter_name, reporter_email, title, detail, about_screen, client_context, recent_errors, expected_attachments, status, submitted_at, received_at) "
                + "select gen_random_uuid(), ?, gen_random_uuid(), 'docente', 'x', 'x@x.org', 'titulo', 'detalle largo', false, '{}', '[]', '[]', 'NEW', now(), now() from generate_series(1, 5)", otherInstituteId);
        UUID message = enqueueFeedback(validPayload(sha256Of(pngOfSize(64)), 64));

        sender.sendDueMessages();

        assertThat(outbox.statusOf(message)).contains(OutboxStatus.SENT);
    }

    @Test
    void endToEndTheTextTravelsThroughTheOutboxAndTheImageThroughTheUploadJob() throws Exception {
        byte[] png = pngOfSize(4096);
        submit(validMeta(TITLE, DETAIL), List.of(image("captura.png", png))).andExpect(status().isCreated());
        UUID submissionId = jdbc.queryForObject("select id from feedback_submission", UUID.class);
        uploadJob.advanceSubmission(submissionId, Instant.now());
        assertThat(statusOfSubmission()).isEqualTo("PENDING");
        sender.sendDueMessages();
        assertThat(statusOfSubmission()).isEqualTo("PENDING");

        uploadJob.advanceSubmission(submissionId, Instant.now());

        assertThat(statusOfSubmission()).isEqualTo("SENT");
        assertThat(count("platform_feedback_attachment")).isEqualTo(1);
        Map<String, Object> stored = jdbc.queryForMap("select * from platform_feedback_attachment");
        assertThat(stored.get("sha256")).isEqualTo(sha256Of(png));
        assertThat(stored.get("content_type")).isEqualTo("image/png");
        assertThat(Files.readAllBytes(Path.of(uploadsDirectory).resolve((String) stored.get("storage_path")))).isEqualTo(png);
        assertThat(jdbc.queryForObject("select uploaded_at is not null from feedback_attachment", Boolean.class)).isTrue();
    }

    @Test
    void endToEndImageTamperedOnDiskIsRejectedByTheCentralAndTheSubmissionIsRejected() throws Exception {
        byte[] png = pngOfSize(4096);
        submit(validMeta(TITLE, DETAIL), List.of(image("captura.png", png))).andExpect(status().isCreated());
        UUID submissionId = jdbc.queryForObject("select id from feedback_submission", UUID.class);
        sender.sendDueMessages();
        String path = jdbc.queryForObject("select storage_path from feedback_attachment", String.class);
        Files.write(Path.of(uploadsDirectory).resolve(path), pngOfSize(4096 + 10));

        uploadJob.advanceSubmission(submissionId, Instant.now());

        assertThat(statusOfSubmission()).isEqualTo("REJECTED");
        assertThat(jdbc.queryForObject("select last_error_code from feedback_submission", String.class)).isEqualTo("ATTACHMENT_REJECTED");
        assertThat(count("platform_feedback_attachment")).isZero();
    }

    @Test
    void attachmentEndpointIsIdempotentByPosition() throws Exception {
        byte[] png = pngOfSize(512);
        UUID messageId = enqueueAndDeliverFeedbackWithImage(png, "image/png");

        uploadAttachment(messageId, 1, png, "image/png", sha256Of(png), CREDENTIAL).andExpect(status().isCreated()).andExpect(jsonPath("$.alreadyStored").value(false));
        uploadAttachment(messageId, 1, png, "image/png", sha256Of(png), CREDENTIAL).andExpect(status().isOk()).andExpect(jsonPath("$.alreadyStored").value(true));

        assertThat(count("platform_feedback_attachment")).isEqualTo(1);
    }

    @Test
    void attachmentEndpointReturnsNotFoundBeforeMessageArrives() throws Exception {
        byte[] png = pngOfSize(512);

        uploadAttachment(UUID.randomUUID(), 1, png, "image/png", sha256Of(png), CREDENTIAL).andExpect(status().isNotFound());
    }

    @Test
    void attachmentEndpointRejectsRevokedOrUnknownCredential() throws Exception {
        byte[] png = pngOfSize(512);
        UUID messageId = enqueueAndDeliverFeedbackWithImage(png, "image/png");

        uploadAttachment(messageId, 1, png, "image/png", sha256Of(png), "ic_unknown").andExpect(status().isUnauthorized());
        jdbc.update("update platform_institute_credential set revoked_at = now()");
        uploadAttachment(messageId, 1, png, "image/png", sha256Of(png), CREDENTIAL).andExpect(status().isUnauthorized());

        assertThat(count("platform_feedback_attachment")).isZero();
    }

    @Test
    void attachmentEndpointOfAnotherInstituteCannotSeeTheMessage() throws Exception {
        byte[] png = pngOfSize(512);
        UUID messageId = enqueueAndDeliverFeedbackWithImage(png, "image/png");
        Long otherInstituteId = jdbc.queryForObject(
                "insert into platform_institute (name, web_address, created_at, created_by_id) values (?, ?, ?, ?) returning id",
                Long.class, "Otro instituto", "https://otro.example.org", LocalDateTime.now(), teacherId);
        jdbc.update("insert into platform_institute_credential (institute_id, token_hash, created_at, created_by_id) values (?, ?, ?, ?)",
                otherInstituteId, credentialHasher.hash("ic_other-credential"), LocalDateTime.now(), teacherId);

        uploadAttachment(messageId, 1, png, "image/png", sha256Of(png), "ic_other-credential").andExpect(status().isNotFound());
    }

    @Test
    void attachmentEndpointRevalidatesImageSignatureAndSha256() throws Exception {
        byte[] notAnImage = new byte[512];
        UUID messageId = enqueueAndDeliverFeedbackWithImage(notAnImage, "image/png");
        byte[] png = pngOfSize(512);

        uploadAttachment(messageId, 1, notAnImage, "image/png", sha256Of(notAnImage), CREDENTIAL).andExpect(status().isUnsupportedMediaType());
        uploadAttachment(messageId, 1, png, "image/png", sha256Of(notAnImage), CREDENTIAL).andExpect(status().isUnprocessableEntity());
        uploadAttachment(messageId, 1, notAnImage, "image/png", "c".repeat(64), CREDENTIAL).andExpect(status().isUnprocessableEntity());

        assertThat(count("platform_feedback_attachment")).isZero();
    }

    @Test
    void attachmentEndpointRejectsDigestOfAnotherImageEvenWhenTheContentIsAValidPng() throws Exception {
        byte[] declared = pngOfSize(512);
        byte[] other = pngOfSize(600);
        UUID messageId = enqueueAndDeliverFeedbackWithImage(declared, "image/png");

        uploadAttachment(messageId, 1, other, "image/png", sha256Of(other), CREDENTIAL).andExpect(status().isUnprocessableEntity());
        uploadAttachment(messageId, 1, other, "image/png", sha256Of(declared), CREDENTIAL).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void attachmentEndpointRejectsUndeclaredPositionUnsupportedTypeAndMalformedDigest() throws Exception {
        byte[] png = pngOfSize(512);
        UUID messageId = enqueueAndDeliverFeedbackWithImage(png, "image/png");

        uploadAttachment(messageId, 2, png, "image/png", sha256Of(png), CREDENTIAL).andExpect(status().isUnprocessableEntity());
        uploadAttachment(messageId, 1, png, "image/gif", sha256Of(png), CREDENTIAL).andExpect(status().isUnsupportedMediaType());
        uploadAttachment(messageId, 1, png, "image/png", "no-es-un-hash", CREDENTIAL).andExpect(status().isBadRequest());
        uploadAttachment(messageId, 4, png, "image/png", sha256Of(png), CREDENTIAL).andExpect(status().isBadRequest());
    }

    @Test
    void attachmentEndpointRejectsBodyLargerThanFiveMegabytes() throws Exception {
        byte[] tooLarge = pngOfSize(5 * 1024 * 1024 + 1);
        byte[] png = pngOfSize(512);
        UUID messageId = enqueueAndDeliverFeedbackWithImage(png, "image/png");

        uploadAttachment(messageId, 1, tooLarge, "image/png", sha256Of(tooLarge), CREDENTIAL).andExpect(status().isPayloadTooLarge());
    }

    @Test
    void attachmentEndpointAcceptsJpegAndStoresItWithTheRealType() throws Exception {
        byte[] jpeg = jpegOfSize(512);
        UUID messageId = enqueueAndDeliverFeedbackWithImage(jpeg, "image/jpeg");

        uploadAttachment(messageId, 1, jpeg, "image/jpeg", sha256Of(jpeg), CREDENTIAL).andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("select storage_path from platform_feedback_attachment", String.class)).endsWith(".jpg");
    }

    private UUID enqueueAndDeliverFeedbackWithImage(byte[] content, String contentType) {
        ObjectNode payload = validPayload(sha256Of(content), content.length);
        ((ObjectNode) payload.get("attachments").get(0)).put("contentType", contentType);
        UUID messageId = enqueueFeedback(payload);
        sender.sendDueMessages();
        assertThat(outbox.statusOf(messageId)).contains(OutboxStatus.SENT);
        return messageId;
    }

    private UUID enqueueFeedback(ObjectNode payload) {
        return transactions.execute(status -> outbox.enqueue("FEEDBACK", 1, payload));
    }

    private ObjectNode validPayload(String sha256, int sizeBytes) {
        try {
            return (ObjectNode) MAPPER.readTree("""
                    {"submittedAt":"2026-12-21T14:03:11Z","activeRole":"docente","reporterName":"Ana Docente","reporterEmail":"ana@ejemplo.org",
                     "title":"%s","detail":"%s","aboutScreen":false,"backendVersion":"53.0.1",
                     "clientContext":{"viewport":"390x840","dpr":3,"pwa":true,"theme":"dark","online":true,"browser":"Chrome 131"},
                     "recentErrors":[],
                     "attachments":[{"position":1,"contentType":"image/png","sizeBytes":%d,"sha256":"%s"}]}
                    """.formatted(TITLE, DETAIL, sizeBytes, sha256));
        } catch (RuntimeException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private ResultActions uploadAttachment(UUID messageId, int position, byte[] content, String contentType, String sha256, String credential) throws Exception {
        return mockMvc.perform(put("/platform-sync/feedback/" + messageId + "/attachments/" + position)
                .header(CREDENTIAL_HEADER, credential)
                .header(SHA_HEADER, sha256)
                .contentType(contentType)
                .content(content));
    }

    private ResultActions submit(String meta, List<MockMultipartFile> images) throws Exception {
        var request = multipart("/feedback")
                .file(new MockMultipartFile("meta", "", MediaType.APPLICATION_JSON_VALUE, meta.getBytes(StandardCharsets.UTF_8)));
        images.forEach(request::file);
        return mockMvc.perform(request.with(user(teacherId.toString()).roles("DOCENTE")));
    }

    private static String validMeta(String title, String detail) {
        return """
                {"title":"%s","detail":"%s","activeRole":"docente","aboutScreen":true,
                 "screenPattern":"/docente/comisiones/:id/notas","screenName":"Notas de la comisión",
                 "clientContext":{"viewport":"390x840","dpr":3,"pwa":true,"theme":"dark","online":true,"browser":"Chrome 131","appVersion":"53.0.1"},
                 "recentErrors":[{"at":"2026-12-21T14:02:50Z","scope":"screen","name":"ApiError","message":"ApiError status=500","status":500,"code":"GRADE_SAVE_FAILED","requestId":"abc"}]}
                """.formatted(title, detail);
    }

    private static MockMultipartFile image(String fileName, byte[] content) {
        return new MockMultipartFile("images", fileName, "image/png", content);
    }

    private static byte[] pngOfSize(int size) {
        byte[] content = new byte[size];
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(signature, 0, content, 0, signature.length);
        return content;
    }

    private static byte[] jpegOfSize(int size) {
        byte[] content = new byte[size];
        content[0] = (byte) 0xFF;
        content[1] = (byte) 0xD8;
        content[2] = (byte) 0xFF;
        return content;
    }

    private static String sha256Of(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (java.security.NoSuchAlgorithmException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    private String statusOfSubmission() {
        return jdbc.queryForObject("select status from feedback_submission", String.class);
    }

    private String lastErrorOf(UUID messageId) {
        return jdbc.queryForObject("select last_error from platform_outbound_message where message_id = ?", String.class, messageId);
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
