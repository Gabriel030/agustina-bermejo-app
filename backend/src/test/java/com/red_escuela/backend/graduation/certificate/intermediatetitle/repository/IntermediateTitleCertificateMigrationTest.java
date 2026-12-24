package com.red_escuela.backend.graduation.certificate.intermediatetitle.repository;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class IntermediateTitleCertificateMigrationTest {

    private static final String SHA = "a".repeat(64);
    private static final String INSERT_REQUEST = "insert into intermediate_title_certificate_request (student_id, program_enrollment_id, "
            + "intermediate_title_id, holder_full_name, title_name, requested_by_id, requested_at, channel, status, rejection_reason, "
            + "resolved_by_id, resolved_at) values (1, 1, 1, 'PEREZ, ANA', 'Técnico', 1, now(), ?, ?, ?, ?, ?)";
    private static final String INSERT_CERTIFICATE = "insert into intermediate_title_certificate (code, request_id, program_enrollment_id, "
            + "student_id, intermediate_title_id, status, issued_at, issued_by_id, snapshot, template_ref, render_engine_version, "
            + "pdf_sha256, revoked_at, revoked_by_id, revocation_reason) values (?, 1, 1, 1, 1, ?, now(), 1, '{}'::jsonb, "
            + "'INTERMEDIATE_TITLE_BUILT_IN_V1', '1', ?, ?, ?, ?)";

    private JdbcTemplate migratedJdbc(MigrationTestDatabase dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("alter table intermediate_title_certificate_request disable trigger all");
        jdbc.execute("alter table intermediate_title_certificate disable trigger all");
        jdbc.execute("alter table curriculum_plan_intermediate_title disable trigger all");
        return jdbc;
    }

    private void insertPending(JdbcTemplate jdbc) {
        jdbc.update(INSERT_REQUEST, "STUDENT", "PENDING", null, null, null);
    }

    private void insertValidCertificate(JdbcTemplate jdbc, String code) {
        jdbc.update(INSERT_CERTIFICATE, code, "VALID", SHA, null, null, null);
    }

    @Test
    void existingTitlesKeepWorkingWithoutResolution() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("alter table curriculum_plan_intermediate_title disable trigger all");
            jdbc.update("insert into curriculum_plan_intermediate_title (curriculum_plan_id, name, valid_from) values (1, 'Técnico', date '2026-01-01')");

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();

            assertThat(jdbc.queryForObject("select resolution from curriculum_plan_intermediate_title", String.class)).isNull();
        }
    }

    @Test
    void resolutionRejectsLineBreaksBlanksAndOverlongValues() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);
            String insert = "insert into curriculum_plan_intermediate_title (curriculum_plan_id, name, valid_from, resolution) values (1, 'T', date '2026-01-01', ?)";

            assertThatThrownBy(() -> jdbc.update(insert, "linea1\nlinea2")).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, "   ")).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, "x".repeat(121))).isInstanceOf(DataIntegrityViolationException.class);
            jdbc.update(insert, "x".repeat(120));
        }
    }

    @Test
    void requestStatusAndChannelMustBeKnownValues() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);

            assertThatThrownBy(() -> jdbc.update(INSERT_REQUEST, "STUDENT", "BOGUS", null, null, null))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(INSERT_REQUEST, "BOGUS", "PENDING", null, null, null))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void aSecondPendingRequestForTheSameEnrollmentAndTitleIsRejectedButARejectedOneIsNot() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);
            insertPending(jdbc);

            assertThatThrownBy(() -> insertPending(jdbc)).isInstanceOf(DataIntegrityViolationException.class);
            jdbc.update("update intermediate_title_certificate_request set status = 'REJECTED', rejection_reason = 'No cumple', resolved_by_id = 1, resolved_at = now()");
            insertPending(jdbc);

            assertThat(jdbc.queryForObject("select count(*) from intermediate_title_certificate_request", Integer.class)).isEqualTo(2);
        }
    }

    @Test
    void resolvedRequestsNeedResolverAndRejectionNeedsReason() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);

            assertThatThrownBy(() -> jdbc.update(INSERT_REQUEST, "STUDENT", "REJECTED", null, 1, java.time.LocalDateTime.of(2026, 1, 1, 0, 0)))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(INSERT_REQUEST, "STUDENT", "APPROVED", "motivo", 1, java.time.LocalDateTime.of(2026, 1, 1, 0, 0)))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void onlyOneValidCertificatePerEnrollmentAndTitleButRevokedOnesDoNotCount() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);
            insertValidCertificate(jdbc, "CODE-A");

            assertThatThrownBy(() -> insertValidCertificate(jdbc, "CODE-B")).isInstanceOf(DataIntegrityViolationException.class);
            jdbc.update("update intermediate_title_certificate set status = 'REVOKED', revoked_at = now(), revoked_by_id = 1, revocation_reason = 'Error'");
            insertValidCertificate(jdbc, "CODE-B");

            assertThat(jdbc.queryForObject("select count(*) from intermediate_title_certificate", Integer.class)).isEqualTo(2);
        }
    }

    @Test
    void revokedCertificateNeedsAllRevocationFieldsAndCodeIsUnique() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);

            assertThatThrownBy(() -> jdbc.update(INSERT_CERTIFICATE, "CODE-A", "REVOKED", SHA, null, null, null))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(INSERT_CERTIFICATE, "CODE-A", "BOGUS", SHA, null, null, null))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void verifiableDocumentRegistryAcceptsTheNewTypeAndTheIssuePermissionIsGranted() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("572")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);

            jdbc.update("insert into verifiable_document (code, document_type, source_id, registered_at) values ('C1', 'INTERMEDIATE_TITLE_CERTIFICATE', 1, now())");

            assertThat(jdbc.queryForList("select rp.role from role_permission rp join permission p on p.id = rp.permission_id "
                    + "where p.code = 'graduation.issue_intermediate_title_certificates' order by rp.role", String.class))
                    .containsExactly("ADMINISTRATIVO", "DIRECTOR", "SUBDIRECTOR");
        }
    }

    @Test
    void existingRequestsKeepWorkingAndDefaultToNoPartialTranscript() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("696")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);

            insertPending(jdbc);

            assertThat(jdbc.queryForObject("select partial_transcript_requested from intermediate_title_certificate_request", Boolean.class)).isFalse();
        }
    }

    @Test
    void partialTranscriptIsUniquePerCertificateAndItsCodeIsUnique() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("696")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);
            jdbc.execute("alter table intermediate_title_partial_transcript disable trigger all");
            String insert = "insert into intermediate_title_partial_transcript (code, certificate_id, issued_at, issued_by_id, snapshot, "
                    + "template_ref, render_engine_version, pdf_sha256) values (?, ?, now(), 1, '{}'::jsonb, 'PARTIAL_TRANSCRIPT_BUILT_IN_V1', '1', ?)";
            jdbc.update(insert, "CODE-A", 1L, SHA);

            assertThatThrownBy(() -> jdbc.update(insert, "CODE-B", 1L, SHA)).isInstanceOf(DataIntegrityViolationException.class);
            assertThatThrownBy(() -> jdbc.update(insert, "CODE-A", 2L, SHA)).isInstanceOf(DataIntegrityViolationException.class);
            jdbc.update(insert, "CODE-B", 2L, SHA);
        }
    }

    @Test
    void verifiableDocumentRegistryAndAuditLogAcceptThePartialTranscriptValues() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("696")) {
            JdbcTemplate jdbc = migratedJdbc(dataSource);

            jdbc.update("insert into verifiable_document (code, document_type, source_id, registered_at) values ('C2', 'PARTIAL_TRANSCRIPT', 1, now())");

            assertThatThrownBy(() -> jdbc.update("insert into verifiable_document (code, document_type, source_id, registered_at) values ('C3', 'BOGUS', 1, now())"))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(jdbc.queryForObject("select pg_get_constraintdef(oid) from pg_constraint where conname = 'ck_audit_log_action'", String.class))
                    .contains("PARTIAL_TRANSCRIPT_ISSUED").contains("INTERMEDIATE_TITLE_CERT_ISSUED");
        }
    }
}
