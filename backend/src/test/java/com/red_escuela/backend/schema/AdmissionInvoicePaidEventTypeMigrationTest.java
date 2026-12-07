package com.red_escuela.backend.schema;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import com.red_escuela.backend.testsupport.SlowTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

@SlowTest(reason = "Migrates a real database to the version before the event type rename, loads publications and migrates to the latest version")
@Tag("migration")
class AdmissionInvoicePaidEventTypeMigrationTest {

    private static final String VERSION_BEFORE_RENAME = "526";
    private static final String OLD_TYPE = "com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent";
    private static final String NEW_TYPE = "com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent";
    private static final String COURSE_LISTENER = "com.red_escuela.backend.enrollment.service.CourseEnrollmentAdmissionPaymentListener.confirmCourseEnrollmentOfPaidAdmission(";
    private static final String UNRELATED_TYPE = "com.red_escuela.backend.billing.events.InvoicePaidEvent";

    @Test
    void completeAndIncompletePublicationsOfTheMovedEventPointToTheNewTypeInEveryEventTable() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(VERSION_BEFORE_RENAME)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            jdbc.execute("create table event_publication_archive (like event_publication including all)");
            insertPublication(jdbc, "event_publication", "00000000-0000-0000-0000-000000000001", COURSE_LISTENER + OLD_TYPE + ")", OLD_TYPE, false);
            insertPublication(jdbc, "event_publication", "00000000-0000-0000-0000-000000000002", COURSE_LISTENER + OLD_TYPE + ")", OLD_TYPE, true);
            insertPublication(jdbc, "event_publication", "00000000-0000-0000-0000-000000000003", "other.Listener.on(" + UNRELATED_TYPE + ")", UNRELATED_TYPE, false);
            insertPublication(jdbc, "event_publication_archive", "00000000-0000-0000-0000-000000000004", COURSE_LISTENER + OLD_TYPE + ")", OLD_TYPE, true);
            insertPublication(jdbc, "event_publication_archive", "00000000-0000-0000-0000-000000000005", "other.Listener.on(" + UNRELATED_TYPE + ")", UNRELATED_TYPE, true);
            jdbc.update("insert into event_publication_dead_letter (publication_id, listener_id, event_type, serialized_event, publication_date, attempts, dead_lettered_at) "
                    + "values ('00000000-0000-0000-0000-000000000006', ?, ?, '{}', now(), 5, now())", COURSE_LISTENER + OLD_TYPE + ")", OLD_TYPE);

            migrateToLatest(dataSource);

            assertThat(typesAndListeners(jdbc, "event_publication")).containsExactlyInAnyOrder(
                    Map.entry(NEW_TYPE, COURSE_LISTENER + NEW_TYPE + ")"),
                    Map.entry(NEW_TYPE, COURSE_LISTENER + NEW_TYPE + ")"),
                    Map.entry(UNRELATED_TYPE, "other.Listener.on(" + UNRELATED_TYPE + ")"));
            assertThat(typesAndListeners(jdbc, "event_publication_archive")).containsExactlyInAnyOrder(
                    Map.entry(NEW_TYPE, COURSE_LISTENER + NEW_TYPE + ")"),
                    Map.entry(UNRELATED_TYPE, "other.Listener.on(" + UNRELATED_TYPE + ")"));
            assertThat(typesAndListeners(jdbc, "event_publication_dead_letter")).containsExactly(Map.entry(NEW_TYPE, COURSE_LISTENER + NEW_TYPE + ")"));
            assertThat(jdbc.queryForObject("select count(*) from event_publication where completion_date is null and event_type = ?", Long.class, NEW_TYPE)).isEqualTo(1L);
            assertThat(jdbc.queryForObject("select count(*) from event_publication where completion_date is not null and event_type = ?", Long.class, NEW_TYPE)).isEqualTo(1L);
        }
    }

    @Test
    void migrationAppliesWhenThereIsNoArchiveTableAndLeavesOtherEventsUntouched() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(VERSION_BEFORE_RENAME)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            insertPublication(jdbc, "event_publication", "00000000-0000-0000-0000-000000000001", COURSE_LISTENER + OLD_TYPE + ")", OLD_TYPE, false);
            insertPublication(jdbc, "event_publication", "00000000-0000-0000-0000-000000000003", "other.Listener.on(" + UNRELATED_TYPE + ")", UNRELATED_TYPE, false);

            migrateToLatest(dataSource);

            assertThat(typesAndListeners(jdbc, "event_publication")).containsExactlyInAnyOrder(
                    Map.entry(NEW_TYPE, COURSE_LISTENER + NEW_TYPE + ")"),
                    Map.entry(UNRELATED_TYPE, "other.Listener.on(" + UNRELATED_TYPE + ")"));
        }
    }

    private static void migrateToLatest(MigrationTestDatabase dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
    }

    private static void insertPublication(JdbcTemplate jdbc, String table, String id, String listenerId, String eventType, boolean completed) {
        jdbc.update("insert into " + table + " (id, listener_id, event_type, serialized_event, publication_date, completion_date) "
                + "values (?::uuid, ?, ?, '{\"invoiceId\":1}', now(), " + (completed ? "now()" : "null") + ")", id, listenerId, eventType);
    }

    private static List<Map.Entry<String, String>> typesAndListeners(JdbcTemplate jdbc, String table) {
        return jdbc.query("select event_type, listener_id from " + table,
                (rs, rowNum) -> Map.entry(rs.getString("event_type"), rs.getString("listener_id")));
    }
}
