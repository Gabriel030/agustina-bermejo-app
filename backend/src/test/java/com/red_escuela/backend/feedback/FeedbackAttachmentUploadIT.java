package com.red_escuela.backend.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.feedback.specialist.FeedbackAttachmentUploadJob;
import com.red_escuela.backend.feedback.specialist.FeedbackSettings;
import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.platform.panel-client.enabled=true",
        "app.platform.panel-client.credential=ic_stub-credential",
        "app.platform.panel-client.tick=PT1H",
        "app.platform.panel-client.initial-delay=PT1H",
        "app.feedback.upload-tick=PT1H"})
class FeedbackAttachmentUploadIT extends AbstractIntegrationTest {

    private static final HttpServer PANEL = startPanelStub();
    private static final Map<Integer, Integer> STATUS_BY_POSITION = new ConcurrentHashMap<>();
    private static final List<RecordedUpload> UPLOADS = new CopyOnWriteArrayList<>();
    private static volatile String retryAfterHeader;

    private record RecordedUpload(String path, String credential, String contentType, String sha256, int bodyBytes) {
    }

    @DynamicPropertySource
    static void panelStub(DynamicPropertyRegistry registry) {
        registry.add("app.platform.panel-client.url", () -> "http://127.0.0.1:" + PANEL.getAddress().getPort());
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PreceptorTestFactory people;
    @Autowired private FeedbackSettings feedbackSettings;
    @Autowired private FeedbackAttachmentUploadJob uploadJob;
    @Autowired private MeterRegistry meterRegistry;

    private Long teacherId;

    @BeforeEach
    void enableFeedbackAndResetThePanelStub() {
        feedbackSettings.setEnabled(true);
        teacherId = people.createPersonWithRole("DOCENTE");
        STATUS_BY_POSITION.clear();
        UPLOADS.clear();
        retryAfterHeader = null;
    }

    @AfterEach
    void restoreState() {
        SecurityContextHolder.clearContext();
        feedbackSettings.setEnabled(false);
        jdbc.update("delete from feedback_submission");
        jdbc.update("delete from platform_outbound_message");
    }

    @Test
    void attachmentUploadWaitsUntilMessageIsSent() throws Exception {
        UUID submissionId = submitWithImages(1);

        uploadJob.advanceSubmission(submissionId, Instant.now());

        assertThat(UPLOADS).isEmpty();
        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
        assertThat(attemptsOf(submissionId)).isZero();
    }

    @Test
    void attachmentUploadSendsPathCredentialContentTypeAndDigestOfTheStoredImage() throws Exception {
        UUID submissionId = submitWithImages(1);
        markMessageSent(submissionId);
        String sha256 = jdbc.queryForObject("select sha256 from feedback_attachment", String.class);
        UUID messageId = outboxMessageIdOf(submissionId);

        uploadJob.advanceSubmission(submissionId, Instant.now());

        assertThat(UPLOADS).hasSize(1);
        RecordedUpload upload = UPLOADS.get(0);
        assertThat(upload.path()).isEqualTo("/platform-sync/feedback/" + messageId + "/attachments/1");
        assertThat(upload.credential()).isEqualTo("ic_stub-credential");
        assertThat(upload.contentType()).isEqualTo("image/png");
        assertThat(upload.sha256()).isEqualTo(sha256);
        assertThat(upload.bodyBytes()).isEqualTo(256);
    }

    @Test
    void submissionWithoutImagesIsSentAsSoonAsTheMessageIsSent() throws Exception {
        UUID submissionId = submitWithImages(0);
        uploadJob.advanceSubmission(submissionId, Instant.now());
        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
        markMessageSent(submissionId);

        uploadJob.advanceSubmission(submissionId, Instant.now());

        assertThat(statusOf(submissionId)).isEqualTo("SENT");
        assertThat(jdbc.queryForObject("select sent_at is not null from feedback_submission", Boolean.class)).isTrue();
        assertThat(UPLOADS).isEmpty();
    }

    @Test
    void submissionStaysPendingUntilMessageSentAndAllImagesUploaded() throws Exception {
        UUID submissionId = submitWithImages(2);
        markMessageSent(submissionId);
        STATUS_BY_POSITION.put(2, 503);
        Instant now = Instant.now();

        uploadJob.advanceSubmission(submissionId, now);

        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
        assertThat(uploadedPositions()).containsExactly(1);
        STATUS_BY_POSITION.put(2, 201);
        UPLOADS.clear();

        uploadJob.advanceSubmission(submissionId, now.plus(Duration.ofMinutes(2)));

        assertThat(UPLOADS).extracting(RecordedUpload::path).hasSize(1).allMatch(path -> path.endsWith("/attachments/2"));
        assertThat(statusOf(submissionId)).isEqualTo("SENT");
        assertThat(uploadedPositions()).containsExactly(1, 2);
    }

    @Test
    void attachmentUploadAppliesIncreasingBackoffOnServerError() throws Exception {
        UUID submissionId = submitWithImages(1);
        markMessageSent(submissionId);
        STATUS_BY_POSITION.put(1, 503);
        Instant now = Instant.parse("2026-12-24T12:00:00Z");

        uploadJob.advanceSubmission(submissionId, now);
        assertThat(nextAttemptOf(submissionId)).isEqualTo(now.plus(Duration.ofMinutes(1)));
        uploadJob.advanceSubmission(submissionId, now.plus(Duration.ofMinutes(1)));
        assertThat(nextAttemptOf(submissionId)).isEqualTo(now.plus(Duration.ofMinutes(1)).plus(Duration.ofMinutes(5)));
        uploadJob.advanceSubmission(submissionId, now.plus(Duration.ofHours(1)));

        assertThat(nextAttemptOf(submissionId)).isEqualTo(now.plus(Duration.ofHours(1)).plus(Duration.ofMinutes(30)));
        assertThat(attemptsOf(submissionId)).isEqualTo(3);
        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
        assertThat(jdbc.queryForObject("select last_error_code from feedback_submission", String.class)).isEqualTo("UPLOAD_FAILED");
    }

    @Test
    void attachmentUploadHonorsRetryAfter() throws Exception {
        UUID submissionId = submitWithImages(1);
        markMessageSent(submissionId);
        STATUS_BY_POSITION.put(1, 429);
        retryAfterHeader = "600";
        Instant now = Instant.parse("2026-12-24T12:00:00Z");

        uploadJob.advanceSubmission(submissionId, now);

        assertThat(nextAttemptOf(submissionId)).isEqualTo(now.plus(Duration.ofMinutes(10)));
    }

    @Test
    void attachmentUploadRetriesWhenTheCentralDoesNotKnowTheMessageYet() throws Exception {
        UUID submissionId = submitWithImages(1);
        markMessageSent(submissionId);
        STATUS_BY_POSITION.put(1, 404);
        Instant now = Instant.parse("2026-12-24T12:00:00Z");

        uploadJob.advanceSubmission(submissionId, now);

        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
        assertThat(nextAttemptOf(submissionId)).isEqualTo(now.plus(Duration.ofMinutes(1)));
    }

    @Test
    void attachmentUploadMarksRejectedOnUnprocessableEntity() throws Exception {
        UUID submissionId = submitWithImages(1);
        markMessageSent(submissionId);
        STATUS_BY_POSITION.put(1, 422);
        double rejectedBefore = rejectedCount("attachment");

        uploadJob.advanceSubmission(submissionId, Instant.now());

        assertThat(statusOf(submissionId)).isEqualTo("REJECTED");
        assertThat(jdbc.queryForObject("select last_error_code from feedback_submission", String.class)).isEqualTo("ATTACHMENT_REJECTED");
        assertThat(rejectedCount("attachment")).isEqualTo(rejectedBefore + 1);
    }

    @Test
    void attachmentUploadKeepsPendingWhenCredentialIsRejected() throws Exception {
        UUID submissionId = submitWithImages(1);
        markMessageSent(submissionId);
        STATUS_BY_POSITION.put(1, 401);
        Instant now = Instant.parse("2026-12-24T12:00:00Z");

        uploadJob.advanceSubmission(submissionId, now);

        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
        assertThat(nextAttemptOf(submissionId)).isEqualTo(now.plus(Duration.ofHours(6)));
        assertThat(jdbc.queryForObject("select last_error_code from feedback_submission", String.class)).isEqualTo("CREDENTIAL_REJECTED");
    }

    @Test
    void submissionIsRejectedWhenTheOutboxRejectsTheMessage() throws Exception {
        UUID submissionId = submitWithImages(1);
        jdbc.update("update platform_outbound_message set last_error = 'REJECTED:UNKNOWN_TYPE' where message_id = ?", outboxMessageIdOf(submissionId));
        double rejectedBefore = rejectedCount("message");

        uploadJob.advanceSubmission(submissionId, Instant.now());

        assertThat(statusOf(submissionId)).isEqualTo("REJECTED");
        assertThat(jdbc.queryForObject("select last_error_code from feedback_submission", String.class)).isEqualTo("MESSAGE_REJECTED");
        assertThat(UPLOADS).isEmpty();
        assertThat(rejectedCount("message")).isEqualTo(rejectedBefore + 1);
    }

    @Test
    void submissionWhoseRetryIsNotDueYetIsNotPickedUp() throws Exception {
        UUID submissionId = submitWithImages(1);
        markMessageSent(submissionId);
        jdbc.update("update feedback_submission set next_attempt_at = now() + interval '1 hour'");

        uploadJob.uploadDueAttachments();

        assertThat(UPLOADS).isEmpty();
        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
    }

    @Test
    void submissionExpiresAfterFourteenDays() throws Exception {
        UUID expiredId = submitWithImages(0);
        double expiredBefore = meterRegistry.get("feedback.submission.expired").counter().count();
        jdbc.update("update feedback_submission set created_at = ? where id = ?", Timestamp.from(Instant.now().minus(Duration.ofDays(14)).minus(Duration.ofMinutes(1))), expiredId);

        uploadJob.uploadDueAttachments();

        assertThat(statusOf(expiredId)).isEqualTo("EXPIRED");
        assertThat(jdbc.queryForObject("select last_error_code from feedback_submission", String.class)).isEqualTo("EXPIRED");
        assertThat(meterRegistry.get("feedback.submission.expired").counter().count()).isEqualTo(expiredBefore + 1);
    }

    @Test
    void submissionYoungerThanFourteenDaysDoesNotExpire() throws Exception {
        UUID submissionId = submitWithImages(0);
        jdbc.update("update feedback_submission set created_at = ? where id = ?", Timestamp.from(Instant.now().minus(Duration.ofDays(14)).plus(Duration.ofMinutes(5))), submissionId);

        uploadJob.uploadDueAttachments();

        assertThat(statusOf(submissionId)).isEqualTo("PENDING");
    }

    @Test
    void gaugesReportPendingImagesAndTheAgeOfTheOldestOne() throws Exception {
        UUID submissionId = submitWithImages(2);
        jdbc.update("update feedback_submission set created_at = ? where id = ?", Timestamp.from(Instant.now().minus(Duration.ofHours(30))), submissionId);

        assertThat(meterRegistry.get("feedback.attachment.upload.pending").gauge().value()).isEqualTo(2.0);
        assertThat(meterRegistry.get("feedback.attachment.upload.oldest.seconds").gauge().value()).isBetween(30.0 * 3600, 30.0 * 3600 + 120);
        markMessageSent(submissionId);
        uploadJob.advanceSubmission(submissionId, Instant.now());
        assertThat(meterRegistry.get("feedback.attachment.upload.pending").gauge().value()).isZero();
        assertThat(meterRegistry.get("feedback.attachment.upload.oldest.seconds").gauge().value()).isZero();
    }

    private double rejectedCount(String reason) {
        return meterRegistry.get("feedback.submission.rejected").tag("reason", reason).counter().count();
    }

    private UUID submitWithImages(int imageCount) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/feedback")
                .file(new MockMultipartFile("meta", "", MediaType.APPLICATION_JSON_VALUE, validMeta().getBytes(StandardCharsets.UTF_8)));
        for (int index = 0; index < imageCount; index++) {
            request.file(new MockMultipartFile("images", "captura" + index + ".png", "image/png", pngOfSize(256)));
        }
        mockMvc.perform(request.with(user(teacherId.toString()).roles("DOCENTE"))).andExpect(status().isCreated());
        return jdbc.queryForObject("select id from feedback_submission", UUID.class);
    }

    private static String validMeta() {
        return """
                {"title":"No puedo cargar la nota","detail":"Al tocar Guardar se queda cargando.","activeRole":"docente","aboutScreen":false,
                 "clientContext":{"viewport":"390x840"},"recentErrors":[]}
                """;
    }

    private void markMessageSent(UUID submissionId) {
        jdbc.update("update platform_outbound_message set sent_at = now() where message_id = ?", outboxMessageIdOf(submissionId));
    }

    private UUID outboxMessageIdOf(UUID submissionId) {
        return jdbc.queryForObject("select outbox_message_id from feedback_submission where id = ?", UUID.class, submissionId);
    }

    private String statusOf(UUID submissionId) {
        return jdbc.queryForObject("select status from feedback_submission where id = ?", String.class, submissionId);
    }

    private int attemptsOf(UUID submissionId) {
        return jdbc.queryForObject("select attempts from feedback_submission where id = ?", Integer.class, submissionId);
    }

    private Instant nextAttemptOf(UUID submissionId) {
        return jdbc.queryForObject("select next_attempt_at from feedback_submission where id = ?", Timestamp.class, submissionId).toInstant();
    }

    private List<Integer> uploadedPositions() {
        return jdbc.queryForList("select position from feedback_attachment where uploaded_at is not null order by position", Integer.class);
    }

    private static byte[] pngOfSize(int size) {
        byte[] content = new byte[size];
        byte[] signature = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        System.arraycopy(signature, 0, content, 0, signature.length);
        return content;
    }

    private static HttpServer startPanelStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/platform-sync/feedback/", exchange -> {
                String path = exchange.getRequestURI().getPath();
                int position = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
                byte[] body = exchange.getRequestBody().readAllBytes();
                UPLOADS.add(new RecordedUpload(path, exchange.getRequestHeaders().getFirst("X-Institute-Credential"),
                        exchange.getRequestHeaders().getFirst("Content-Type"), exchange.getRequestHeaders().getFirst("X-Content-Sha256"), body.length));
                if (retryAfterHeader != null) {
                    exchange.getResponseHeaders().add("Retry-After", retryAfterHeader);
                }
                exchange.sendResponseHeaders(STATUS_BY_POSITION.getOrDefault(position, 201), -1);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
