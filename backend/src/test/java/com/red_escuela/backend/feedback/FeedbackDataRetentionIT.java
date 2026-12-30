package com.red_escuela.backend.feedback;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.feedback.specialist.FeedbackDataRetentionJob;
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

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@SpringBootTest
@ActiveProfiles("test")
class FeedbackDataRetentionIT extends AbstractIntegrationTest {

    private static final Instant NOW = Instant.parse("2027-01-31T06:55:00Z");
    private static final Duration RETENTION = Duration.ofDays(30);

    @Autowired private JdbcTemplate jdbc;
    @Autowired private PreceptorTestFactory people;
    @Autowired private FileStorageService fileStorageService;
    @Autowired private FeedbackDataRetentionJob retentionJob;

    private Long teacherId;

    @BeforeEach
    void createTheSubmitter() {
        teacherId = people.createPersonWithRole("DOCENTE");
    }

    @AfterEach
    void clearSubmissions() {
        jdbc.update("delete from feedback_submission");
    }

    @Test
    void retentionJobDeletesFilesAndBlanksTextAfterThirtyDays() {
        UUID submissionId = insertSubmission("SENT", NOW.minus(RETENTION).minusSeconds(1), NOW.minus(RETENTION).minusSeconds(1));
        String firstPath = storeAttachment(submissionId, 1);
        String secondPath = storeAttachment(submissionId, 2);

        int purged = retentionJob.purgeExpiredSubmissions(NOW);

        assertThat(purged).isEqualTo(1);
        assertThat(fileStorageService.exists(firstPath)).isFalse();
        assertThat(fileStorageService.exists(secondPath)).isFalse();
        assertThat(attachmentCount(submissionId)).isZero();
        Map<String, Object> row = jdbc.queryForMap("select title, detail, client_context::text as client_context, recent_errors::text as recent_errors, purged_at, status from feedback_submission where id = ?", submissionId);
        assertThat(row.get("title")).isEqualTo("");
        assertThat(row.get("detail")).isEqualTo("");
        assertThat(row.get("client_context")).isEqualTo("{}");
        assertThat(row.get("recent_errors")).isEqualTo("[]");
        assertThat(row.get("status")).isEqualTo("SENT");
        assertThat(((Timestamp) row.get("purged_at")).toInstant()).isEqualTo(NOW);
    }

    @Test
    void submissionSentExactlyThirtyDaysAgoIsPurged() {
        UUID submissionId = insertSubmission("SENT", NOW.minus(RETENTION), NOW.minus(RETENTION));

        retentionJob.purgeExpiredSubmissions(NOW);

        assertThat(isPurged(submissionId)).isTrue();
    }

    @Test
    void submissionSentOneSecondBeforeThirtyDaysIsKept() {
        UUID submissionId = insertSubmission("SENT", NOW.minus(RETENTION).plusSeconds(1), NOW.minus(RETENTION).plusSeconds(1));
        String path = storeAttachment(submissionId, 1);

        int purged = retentionJob.purgeExpiredSubmissions(NOW);

        assertThat(purged).isZero();
        assertThat(isPurged(submissionId)).isFalse();
        assertThat(fileStorageService.exists(path)).isTrue();
        assertThat(attachmentCount(submissionId)).isEqualTo(1);
        fileStorageService.delete(path);
    }

    @Test
    void rejectedAndExpiredSubmissionsArePurgedThirtyDaysAfterCreation() {
        Instant old = NOW.minus(RETENTION).minusSeconds(1);
        UUID rejectedId = insertSubmission("REJECTED", old, null);
        UUID expiredId = insertSubmission("EXPIRED", old, null);

        int purged = retentionJob.purgeExpiredSubmissions(NOW);

        assertThat(purged).isEqualTo(2);
        assertThat(isPurged(rejectedId)).isTrue();
        assertThat(isPurged(expiredId)).isTrue();
    }

    @Test
    void pendingSubmissionIsNeverPurgedNoMatterHowOld() {
        UUID submissionId = insertSubmission("PENDING", NOW.minus(Duration.ofDays(400)), null);
        String path = storeAttachment(submissionId, 1);

        int purged = retentionJob.purgeExpiredSubmissions(NOW);

        assertThat(purged).isZero();
        assertThat(isPurged(submissionId)).isFalse();
        assertThat(fileStorageService.exists(path)).isTrue();
        fileStorageService.delete(path);
    }

    @Test
    void purgedSubmissionIsNotProcessedTwice() {
        UUID submissionId = insertSubmission("SENT", NOW.minus(Duration.ofDays(40)), NOW.minus(Duration.ofDays(40)));
        retentionJob.purgeExpiredSubmissions(NOW);
        Instant firstPurgeAt = purgedAtOf(submissionId);

        int second = retentionJob.purgeExpiredSubmissions(NOW.plus(Duration.ofDays(5)));

        assertThat(second).isZero();
        assertThat(purgedAtOf(submissionId)).isEqualTo(firstPurgeAt);
    }

    @Test
    void missingAttachmentFileDoesNotBreakTheJob() {
        UUID brokenId = insertSubmission("SENT", NOW.minus(Duration.ofDays(40)), NOW.minus(Duration.ofDays(40)));
        String brokenPath = storeAttachment(brokenId, 1);
        fileStorageService.delete(brokenPath);
        UUID healthyId = insertSubmission("SENT", NOW.minus(Duration.ofDays(41)), NOW.minus(Duration.ofDays(41)));
        String healthyPath = storeAttachment(healthyId, 1);

        int purged = retentionJob.purgeExpiredSubmissions(NOW);

        assertThat(purged).isEqualTo(2);
        assertThat(isPurged(brokenId)).isTrue();
        assertThat(isPurged(healthyId)).isTrue();
        assertThat(fileStorageService.exists(healthyPath)).isFalse();
        assertThat(attachmentCount(brokenId)).isZero();
    }

    @Test
    void submissionsSentAfterTheCutoffAreKeptWhileOldOnesInTheSameRunArePurged() {
        UUID oldId = insertSubmission("SENT", NOW.minus(Duration.ofDays(60)), NOW.minus(Duration.ofDays(60)));
        UUID recentId = insertSubmission("SENT", NOW.minus(Duration.ofDays(2)), NOW.minus(Duration.ofDays(2)));

        List<UUID> purgedIds = List.of(oldId, recentId);
        retentionJob.purgeExpiredSubmissions(NOW);

        assertThat(purgedIds).filteredOn(this::isPurged).containsExactly(oldId);
    }

    private UUID insertSubmission(String status, Instant createdAt, Instant sentAt) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into feedback_submission (id, submitted_by_person_id, active_role, title, detail, about_screen, client_context, recent_errors,
                    status, attempts, next_attempt_at, created_at, sent_at)
                values (?, ?, 'docente', 'No puedo cargar la nota', 'Al tocar Guardar se queda cargando.', false, '{"viewport":"390x840"}'::jsonb,
                    '[{"name":"ApiError"}]'::jsonb, ?, 0, ?, ?, ?)
                """, id, teacherId, status, Timestamp.from(createdAt), Timestamp.from(createdAt), sentAt == null ? null : Timestamp.from(sentAt));
        return id;
    }

    private String storeAttachment(UUID submissionId, int position) {
        byte[] content = new byte[64];
        System.arraycopy(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, 0, content, 0, 8);
        content[63] = (byte) position;
        StoredFeedbackImage stored = fileStorageService.storeFeedbackImage(submissionId, content, "image/png");
        jdbc.update("insert into feedback_attachment (id, submission_id, position, storage_path, content_type, size_bytes, sha256) values (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), submissionId, position, stored.relativePath(), stored.contentType(), stored.sizeBytes(), stored.sha256());
        return stored.relativePath();
    }

    private boolean isPurged(UUID submissionId) {
        return jdbc.queryForObject("select purged_at is not null from feedback_submission where id = ?", Boolean.class, submissionId);
    }

    private Instant purgedAtOf(UUID submissionId) {
        return jdbc.queryForObject("select purged_at from feedback_submission where id = ?", Timestamp.class, submissionId).toInstant();
    }

    private int attachmentCount(UUID submissionId) {
        return jdbc.queryForObject("select count(*) from feedback_attachment where submission_id = ?", Integer.class, submissionId);
    }
}
