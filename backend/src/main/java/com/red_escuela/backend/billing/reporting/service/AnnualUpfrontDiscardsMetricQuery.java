package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.reporting.domain.CountValue;
import com.red_escuela.backend.billing.reporting.domain.MetricFilter;
import com.red_escuela.backend.billing.reporting.domain.MetricPanel;
import com.red_escuela.backend.billing.reporting.domain.MetricSeriesBuilder;
import com.red_escuela.backend.billing.reporting.domain.MetricUnit;
import com.red_escuela.backend.billing.reporting.domain.MonthlyMetric;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;

@Component
public class AnnualUpfrontDiscardsMetricQuery implements MetricQuery {

    static final String CANCELLED_BY_STUDENT = "cancelledByStudent";
    static final String DEADLINE_EXPIRED = "deadlineExpired";
    static final String PAYMENT_REJECTED = "paymentRejected";
    static final String WITHDRAWAL = "withdrawal";

    private final NamedParameterJdbcTemplate jdbc;

    public AnnualUpfrontDiscardsMetricQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public MetricPanel panel() {
        return MetricPanel.ANNUAL_UPFRONT_DISCARDS;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public MonthlyMetric findSeries(MetricFilter filter) {
        if (filter.course().isPresent()) {
            return MonthlyMetric.unavailable(panel(), filter.range());
        }
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("from", Date.valueOf(filter.range().firstDay()))
                .addValue("to", Date.valueOf(filter.range().dayAfterLastDay()))
                .addValue("currency", filter.currency().name());
        filter.program().ifPresent(programId -> parameters.addValue("programId", programId));
        String programScope = filter.program().isPresent() ? " and e.program_id = :programId" : "";
        MetricSeriesBuilder series = new MetricSeriesBuilder(filter.range(), filter.currency())
                .declare(CANCELLED_BY_STUDENT, MetricUnit.COUNT)
                .declare(DEADLINE_EXPIRED, MetricUnit.COUNT)
                .declare(PAYMENT_REJECTED, MetricUnit.COUNT)
                .declare(WITHDRAWAL, MetricUnit.COUNT);
        jdbc.query("select to_char(r.decided_at, 'YYYY-MM') as month, "
                        + "count(*) filter (where r.discard_reason = 'CANCELLED_BY_STUDENT') as cancelled_by_student, "
                        + "count(*) filter (where r.discard_reason = 'DEADLINE_EXPIRED') as deadline_expired, "
                        + "count(*) filter (where r.discard_reason = 'PAYMENT_REJECTED') as payment_rejected, "
                        + "count(*) filter (where r.discard_reason = 'WITHDRAWAL') as withdrawal "
                        + "from annual_upfront_request r join invoice i on i.id = r.invoice_id "
                        + "join program_enrollment e on e.id = r.program_enrollment_id "
                        + "where r.status = 'DISCARDED' and r.decided_at >= :from and r.decided_at < :to and i.currency = :currency" + programScope
                        + " group by 1 order by 1",
                parameters, row -> {
                    var month = MonthlyRows.monthOf(row);
                    series.put(CANCELLED_BY_STUDENT, month, new CountValue(row.getLong("cancelled_by_student")));
                    series.put(DEADLINE_EXPIRED, month, new CountValue(row.getLong("deadline_expired")));
                    series.put(PAYMENT_REJECTED, month, new CountValue(row.getLong("payment_rejected")));
                    series.put(WITHDRAWAL, month, new CountValue(row.getLong("withdrawal")));
                });
        return MonthlyMetric.available(panel(), filter.range(), series.build());
    }
}
