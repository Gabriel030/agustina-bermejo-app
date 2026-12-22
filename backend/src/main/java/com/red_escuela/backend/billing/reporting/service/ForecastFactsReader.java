package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.reporting.domain.ForecastEnrollmentRef;
import com.red_escuela.backend.billing.reporting.domain.ForecastIssuedFact;
import com.red_escuela.backend.billing.reporting.domain.ForecastOffer;
import com.red_escuela.backend.billing.reporting.domain.ForecastOfferType;
import com.red_escuela.backend.billing.reporting.domain.ForecastPaidFact;
import com.red_escuela.backend.billing.reporting.domain.MetricFilter;
import com.red_escuela.backend.shared.domain.Currency;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class ForecastFactsReader {

    private static final String PROGRAM_ENROLLMENTS = "select pe.id as enrollment_id, p.id as offer_id, p.name from program_enrollment pe "
            + "join program p on p.id = pe.program_id where pe.status in ('ENROLLED', 'PAUSED') and p.currency = :currency";
    private static final String COURSE_ENROLLMENTS = "select ce.id as enrollment_id, c.id as offer_id, c.name from course_enrollment ce "
            + "join course c on c.id = ce.course_id where ce.status = 'ENROLLED' and c.currency = :currency";

    private final NamedParameterJdbcTemplate jdbc;

    public ForecastFactsReader(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ForecastPaidFact> findPaid(MetricFilter filter) {
        InvoiceScope scope = InvoiceScope.of(filter, "i");
        return jdbc.query("with current_allocation as (" + OnTimePaymentMetricQuery.CURRENT_ALLOCATION + ") "
                        + "select to_char(ca.effective_date, 'YYYY-MM') as month, sum(ca.amount) as paid "
                        + "from current_allocation ca join invoice i on i.id = ca.invoice_id "
                        + "where ca.effective_date >= :from and ca.effective_date < :to" + scope.conditions() + " group by 1 order by 1",
                scope.parameters(), (row, index) -> new ForecastPaidFact(MonthlyRows.monthOf(row), MonthlyRows.moneyOf(row, "paid", filter.currency())));
    }

    public List<ForecastIssuedFact> findIssuedPending(MetricFilter filter) {
        InvoiceScope scope = InvoiceScope.of(filter, "i");
        return jdbc.query("select i.due_date, i.outstanding_amount from invoice i where i.document_status = 'ISSUED' "
                        + "and i.payment_status in ('PENDING', 'OVERDUE', 'PAYMENT_UNDER_REVIEW') and i.outstanding_amount > 0" + scope.conditions()
                        + " order by i.due_date, i.id",
                scope.parameters(), (row, index) -> new ForecastIssuedFact(row.getDate("due_date").toLocalDate(),
                        MonthlyRows.moneyOf(row, "outstanding_amount", filter.currency())));
    }

    public List<ForecastEnrollmentRef> findActiveEnrollments(Currency currency, Long programId, Long courseId) {
        MapSqlParameterSource parameters = new MapSqlParameterSource("currency", currency.name());
        List<ForecastEnrollmentRef> enrollments = new ArrayList<>();
        if (courseId == null) {
            String programFilter = programId == null ? "" : " and pe.program_id = :programId";
            parameters.addValue("programId", programId);
            enrollments.addAll(enrollmentsOf(PROGRAM_ENROLLMENTS + programFilter + " order by pe.id", parameters, ForecastOfferType.PROGRAM));
        }
        if (programId == null) {
            String courseFilter = courseId == null ? "" : " and ce.course_id = :courseId";
            parameters.addValue("courseId", courseId);
            enrollments.addAll(enrollmentsOf(COURSE_ENROLLMENTS + courseFilter + " order by ce.id", parameters, ForecastOfferType.COURSE));
        }
        return enrollments;
    }

    private List<ForecastEnrollmentRef> enrollmentsOf(String sql, MapSqlParameterSource parameters, ForecastOfferType type) {
        return jdbc.query(sql, parameters, (row, index) -> new ForecastEnrollmentRef(
                new ForecastOffer(type, row.getLong("offer_id"), row.getString("name")), row.getLong("enrollment_id")));
    }
}
