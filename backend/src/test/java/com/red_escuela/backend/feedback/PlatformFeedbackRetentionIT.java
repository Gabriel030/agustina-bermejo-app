package com.red_escuela.backend.feedback;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.feedback.specialist.PlatformFeedbackRetentionJob;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.StoredFeedbackImage;
import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.platform.panel.enabled=true")
class PlatformFeedbackRetentionIT extends AbstractIntegrationTest {

    private static final Instant NOW = Instant.parse("2027-03-31T07:10:00Z");
    private static final Instant TWELVE_MONTHS_AGO = NOW.atZone(ZoneOffset.UTC).minusMonths(12).toInstant();

    @Autowired private JdbcTemplate jdbc;
    @Autowired private PreceptorTestFactory people;
    @Autowired private FileStorageService fileStorageService;
    @Autowired private PlatformFeedbackRetentionJob retentionJob;

    private Long adminId;
    private Long instituteId;

    @BeforeEach
    void registerAnInstitute() {
        adminId = people.createPersonWithRole("PLATFORM_ADMIN");
        instituteId = jdbc.queryForObject("insert into platform_institute (name, web_address, environment, created_at, created_by_id) values ('Norte', 'https://norte.example.org', 'PROD', now(), ?) returning id",
                Long.class, adminId);
    }

    @AfterEach
    void clearState() {
        jdbc.update("delete from platform_feedback_note");
        jdbc.update("delete from platform_feedback_attachment");
        jdbc.update("delete from platform_feedback");
        jdbc.update("delete from platform_instance_health_event");
        jdbc.update("delete from platform_instance_health");
        jdbc.update("delete from platform_institute");
    }

    @Test
    void centralRetentionDeletesAfterTwelveMonthsFromResolved() {
        Instant received = TWELVE_MONTHS_AGO.minus(Duration.ofDays(90));
        UUID feedbackId = insertFeedback("RESOLVED", received, TWELVE_MONTHS_AGO);
        String path = storeAttachment(feedbackId, 1);
        insertNote(feedbackId);

        int purged = retentionJob.purgeExpiredFeedback(NOW);

        assertThat(purged).isEqualTo(1);
        assertThat(count("platform_feedback")).isZero();
        assertThat(count("platform_feedback_attachment")).isZero();
        assertThat(count("platform_feedback_note")).isZero();
        assertThat(fileStorageService.exists(path)).isFalse();
    }

    @Test
    void reporterContactIsDeletedWithRetention() {
        insertFeedback("RESOLVED", TWELVE_MONTHS_AGO, TWELVE_MONTHS_AGO);

        retentionJob.purgeExpiredFeedback(NOW);

        assertThat(jdbc.queryForObject("select count(*) from platform_feedback where reporter_name = 'Rosario Quispe' or reporter_email = 'rosario.quispe@example.org'", Integer.class)).isZero();
    }

    @Test
    void recentlyResolvedFeedbackIsKeptEvenIfReceivedLongAgo() {
        Instant received = TWELVE_MONTHS_AGO.minus(Duration.ofDays(200));
        UUID feedbackId = insertFeedback("RESOLVED", received, TWELVE_MONTHS_AGO.plusSeconds(1));
        String path = storeAttachment(feedbackId, 1);
        insertNote(feedbackId);

        int purged = retentionJob.purgeExpiredFeedback(NOW);

        assertThat(purged).isZero();
        assertThat(count("platform_feedback")).isEqualTo(1);
        assertThat(count("platform_feedback_attachment")).isEqualTo(1);
        assertThat(count("platform_feedback_note")).isEqualTo(1);
        assertThat(fileStorageService.exists(path)).isTrue();
        fileStorageService.delete(path);
    }

    @Test
    void unresolvedFeedbackIsDeletedTwelveMonthsAfterReceived() {
        UUID newId = insertFeedback("NEW", TWELVE_MONTHS_AGO, null);
        UUID seenId = insertFeedback("SEEN", TWELVE_MONTHS_AGO, NOW.minusSeconds(60));

        int purged = retentionJob.purgeExpiredFeedback(NOW);

        assertThat(purged).isEqualTo(2);
        assertThat(exists(newId)).isFalse();
        assertThat(exists(seenId)).isFalse();
    }

    @Test
    void unresolvedFeedbackReceivedOneSecondInsideTheTwelveMonthsIsKept() {
        UUID feedbackId = insertFeedback("NEW", TWELVE_MONTHS_AGO.plusSeconds(1), null);

        int purged = retentionJob.purgeExpiredFeedback(NOW);

        assertThat(purged).isZero();
        assertThat(exists(feedbackId)).isTrue();
    }

    @Test
    void reopenedFeedbackIsMeasuredFromReceivedNotFromTheOldResolution() {
        UUID feedbackId = insertFeedback("SEEN", TWELVE_MONTHS_AGO.plusSeconds(60), TWELVE_MONTHS_AGO.minus(Duration.ofDays(1)));

        int purged = retentionJob.purgeExpiredFeedback(NOW);

        assertThat(purged).isZero();
        assertThat(exists(feedbackId)).isTrue();
    }

    @Test
    void missingAttachmentFileDoesNotBreakTheJob() {
        UUID brokenId = insertFeedback("RESOLVED", TWELVE_MONTHS_AGO, TWELVE_MONTHS_AGO);
        fileStorageService.delete(storeAttachment(brokenId, 1));
        UUID healthyId = insertFeedback("RESOLVED", TWELVE_MONTHS_AGO, TWELVE_MONTHS_AGO.minusSeconds(5));
        String healthyPath = storeAttachment(healthyId, 1);

        int purged = retentionJob.purgeExpiredFeedback(NOW);

        assertThat(purged).isEqualTo(2);
        assertThat(count("platform_feedback")).isZero();
        assertThat(fileStorageService.exists(healthyPath)).isFalse();
    }

    private UUID insertFeedback(String status, Instant receivedAt, Instant statusChangedAt) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into platform_feedback (id, institute_id, external_id, active_role, reporter_name, reporter_email, title, detail, about_screen,
                    client_context, recent_errors, expected_attachments, status, submitted_at, received_at, status_changed_at)
                values (?, ?, ?, 'docente', 'Rosario Quispe', 'rosario.quispe@example.org', 'No carga la nota', 'Detalle suficiente del problema', false,
                    '{}'::jsonb, '[]'::jsonb, '[]'::jsonb, ?, ?, ?, ?)
                """, id, instituteId, UUID.randomUUID(), status, Timestamp.from(receivedAt), Timestamp.from(receivedAt),
                statusChangedAt == null ? null : Timestamp.from(statusChangedAt));
        return id;
    }

    private void insertNote(UUID feedbackId) {
        jdbc.update("insert into platform_feedback_note (id, feedback_id, author_person_id, body, created_at) values (?, ?, ?, 'Hablamos por mail', now())",
                UUID.randomUUID(), feedbackId, adminId);
    }

    private String storeAttachment(UUID feedbackId, int position) {
        byte[] content = new byte[64];
        System.arraycopy(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, 0, content, 0, 8);
        StoredFeedbackImage stored = fileStorageService.storeFeedbackImage(feedbackId, content, "image/png");
        jdbc.update("insert into platform_feedback_attachment (id, feedback_id, position, storage_path, content_type, size_bytes, sha256) values (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), feedbackId, position, stored.relativePath(), stored.contentType(), stored.sizeBytes(), stored.sha256());
        return stored.relativePath();
    }

    private boolean exists(UUID feedbackId) {
        return jdbc.queryForObject("select count(*) from platform_feedback where id = ?", Integer.class, feedbackId) == 1;
    }

    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }
}
