package com.red_escuela.backend.billing.courseupfront.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class CourseUpfrontAcceptanceStore {

    private final NamedParameterJdbcTemplate jdbc;

    public CourseUpfrontAcceptanceStore(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean isOwnInvoice(Long invoiceId, Long studentId) {
        return !jdbc.queryForList("""
                select i.id from invoice i join student_current_account a on a.id = i.student_current_account_id
                where i.id = :invoiceId and a.student_id = :studentId
                """, new MapSqlParameterSource().addValue("invoiceId", invoiceId).addValue("studentId", studentId), Long.class).isEmpty();
    }

    public List<Long> findUpfrontCourseEnrollmentIds(Collection<Long> invoiceIds, Long studentId) {
        return jdbc.queryForList("""
                select distinct l.course_enrollment_id
                from invoice i
                join student_current_account a on a.id = i.student_current_account_id
                join invoice_line l on l.invoice_id = i.id
                where i.id in (:invoiceIds) and a.student_id = :studentId and i.issuing_reason = 'COURSE_UPFRONT_RUN' and l.course_enrollment_id is not null
                order by l.course_enrollment_id
                """, new MapSqlParameterSource().addValue("invoiceIds", invoiceIds).addValue("studentId", studentId), Long.class);
    }

    public Optional<LocalDateTime> findAcceptedAt(Long courseEnrollmentId, String version) {
        return jdbc.query("select accepted_at from course_upfront_acceptance where course_enrollment_id = :enrollmentId and terms_version = :version",
                new MapSqlParameterSource().addValue("enrollmentId", courseEnrollmentId).addValue("version", version),
                (rs, rowNumber) -> rs.getTimestamp("accepted_at").toLocalDateTime()).stream().findFirst();
    }

    public void recordAcceptance(Long courseEnrollmentId, Long personId, String version, String text, LocalDateTime acceptedAt) {
        jdbc.update("""
                insert into course_upfront_acceptance (course_enrollment_id, accepted_by_person_id, terms_version, terms_text, accepted_at)
                values (:enrollmentId, :personId, :version, :text, :acceptedAt)
                on conflict (course_enrollment_id, terms_version) do nothing
                """, new MapSqlParameterSource().addValue("enrollmentId", courseEnrollmentId).addValue("personId", personId).addValue("version", version)
                .addValue("text", text).addValue("acceptedAt", Timestamp.valueOf(acceptedAt)));
    }
}
