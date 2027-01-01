package com.red_escuela.backend.enrollment;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("migration")
class CourseEnrollmentAgreedPriceMigrationTest {

    private static final List<String> SEEDED_TABLES = List.of("term", "course", "course_enrollment",
            "course_enrollment_application", "academic_offering_cycle", "price", "price_version");

    @Test
    void existingEnrollmentsAndApplicationsKeepThePriceChargedToday() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("797")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            seed(jdbc);

            Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target("799").load().migrate();

            assertThat(enrollmentPrice(jdbc, 1)).isEqualTo(11L);
            assertThat(enrollmentPrice(jdbc, 2)).isEqualTo(12L);
            assertThat(enrollmentPrice(jdbc, 3)).isNull();
            assertThat(enrollmentPrice(jdbc, 4)).isEqualTo(21L);
            assertThat(enrollmentPrice(jdbc, 5)).isEqualTo(12L);
            assertThat(applicationPrice(jdbc, 1)).isEqualTo(11L);
            assertThat(applicationPrice(jdbc, 2)).isEqualTo(12L);
            assertThat(applicationPrice(jdbc, 3)).isNull();
            assertThat(applicationPrice(jdbc, 4)).isNull();
        }
    }

    private Long enrollmentPrice(JdbcTemplate jdbc, long id) {
        return jdbc.queryForObject("select agreed_price_version_id from course_enrollment where id = ?", Long.class, id);
    }

    private Long applicationPrice(JdbcTemplate jdbc, long id) {
        return jdbc.queryForObject("select agreed_price_version_id from course_enrollment_application where id = ?", Long.class, id);
    }

    private void seed(JdbcTemplate jdbc) {
        SEEDED_TABLES.forEach(table -> jdbc.execute("alter table " + table + " disable trigger all"));
        jdbc.update("insert into term (id, year_number, status, start_date, end_date, enrollment_start, enrollment_end) "
                + "overriding system value values (1, 2027, 'ACTIVE', now(), now() + interval '9 months', now(), now() + interval '1 month')");
        jdbc.update("insert into course (id, term_id, currency) overriding system value values (1, 1, 'ARS')");
        edition(jdbc, 1, -30);
        edition(jdbc, 2, 30);
        edition(jdbc, 4, -30);
        jdbc.update("insert into price (id, course_id, fee_type, currency, description) overriding system value "
                + "values (1, 1, 'MONTHLY_INSTALLMENT', 'ARS', 'Cuota')");
        jdbc.update("insert into price (id, course_id, academic_offering_cycle_id, fee_type, currency, description) overriding system value "
                + "values (2, 1, 4, 'MONTHLY_INSTALLMENT', 'ARS', 'Cuota de comisión')");
        version(jdbc, 11, 1, "SUPERSEDED", -60);
        version(jdbc, 12, 1, "EFFECTIVE", -10);
        version(jdbc, 13, 1, "SCHEDULED", 10);
        version(jdbc, 21, 2, "EFFECTIVE", -5);
        enrollment(jdbc, 1, 1, "ENROLLED");
        enrollment(jdbc, 2, 2, "ENROLLED");
        enrollment(jdbc, 3, 2, "WAITLISTED");
        enrollment(jdbc, 4, 4, "ENROLLED");
        enrollment(jdbc, 5, 2, "WAITLISTED");
        jdbc.update("update course_enrollment set seat_held_until = now() where id = 5");
        application(jdbc, 1, 1, null, false);
        application(jdbc, 2, 2, null, false);
        application(jdbc, 3, 2, 3L, false);
        application(jdbc, 4, 2, null, true);
        SEEDED_TABLES.forEach(table -> jdbc.execute("alter table " + table + " enable trigger all"));
    }

    private void edition(JdbcTemplate jdbc, long id, int startsInDays) {
        jdbc.update("insert into academic_offering_cycle (id, term_id, course_id, status, created_by, created_at, start_date) "
                + "overriding system value values (?, 1, 1, 'APPROVED', 1, now(), current_date + ?)", id, startsInDays);
    }

    private void version(JdbcTemplate jdbc, long id, long priceId, String status, int effectiveInDays) {
        jdbc.update("insert into price_version (id, price_id, amount, amount_currency, effective_from, status, change_reason, proposed_by_id, proposed_at, "
                + "decided_by_id, decided_at, direct_publication) overriding system value "
                + "values (?, ?, 1000, 'ARS', current_date + ?, ?, 'Carga', 1, now(), 1, now(), true)", id, priceId, effectiveInDays, status);
    }

    private void enrollment(JdbcTemplate jdbc, long id, long editionId, String status) {
        jdbc.update("insert into course_enrollment (id, student_id, course_id, academic_offering_cycle_id, status, enrollment_date) "
                + "overriding system value values (?, ?, 1, ?, ?, now())", id, id, editionId, status);
    }

    private void application(JdbcTemplate jdbc, long id, long editionId, Long enrollmentId, boolean cancelled) {
        jdbc.update("insert into course_enrollment_application (id, student_id, course_id, academic_offering_cycle_id, course_enrollment_id, cancelled_at) "
                + "overriding system value values (?, ?, 1, ?, ?, case when ? then now() end)", id, id, editionId, enrollmentId, cancelled);
    }
}
