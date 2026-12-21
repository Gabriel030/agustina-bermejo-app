package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.reporting.domain.CountValue;
import com.red_escuela.backend.billing.reporting.domain.MetricFilter;
import com.red_escuela.backend.billing.reporting.domain.MetricPanel;
import com.red_escuela.backend.billing.reporting.domain.MetricSeriesBuilder;
import com.red_escuela.backend.billing.reporting.domain.MonthlyMetric;
import com.red_escuela.backend.billing.reporting.domain.PercentValue;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;

@Component
@Transactional(readOnly = true)
public class OnTimeByProgramMetricQuery implements MetricQuery {

    static final String ON_TIME_PERCENT_PREFIX = "onTimePercent.program.";
    static final String CONSIDERED_PREFIX = "consideredInvoices.program.";

    private final NamedParameterJdbcTemplate jdbc;

    public OnTimeByProgramMetricQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public MetricPanel panel() {
        return MetricPanel.ON_TIME_BY_PROGRAM;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public MonthlyMetric findSeries(MetricFilter filter) {
        InvoiceScope scope = InvoiceScope.of(filter, "i");
        scope.parameters().addValue("today", Date.valueOf(ApplicationTime.today()));
        MetricSeriesBuilder series = new MetricSeriesBuilder(filter.range(), filter.currency());
        jdbc.query("with current_allocation as (" + OnTimePaymentMetricQuery.CURRENT_ALLOCATION + ") "
                        + "select program_id, month, count(*) as considered, count(*) filter (where effective_date <= due_date) as on_time from ("
                        + "select ip.program_id, to_char(i.issue_date, 'YYYY-MM') as month, i.due_date, ca.effective_date "
                        + "from invoice i "
                        + "join (select distinct l.invoice_id, pe.program_id from invoice_line l join program_enrollment pe on pe.id = l.program_enrollment_id) ip on ip.invoice_id = i.id "
                        + "left join current_allocation ca on ca.invoice_id = i.id "
                        + "where i.document_status = 'ISSUED' and i.document_type = 'INVOICE' and i.total > 0 and i.payment_status <> 'CANCELLED' "
                        + "and i.issue_date >= :from and i.issue_date < :to"
                        + " and (ca.invoice_id is not null or (i.payment_status in ('PENDING', 'OVERDUE') and i.due_date < :today))"
                        + scope.conditions() + ") considered_invoices group by program_id, month order by program_id, month",
                scope.parameters(), row -> {
                    var month = MonthlyRows.monthOf(row);
                    long programId = row.getLong("program_id");
                    long considered = row.getLong("considered");
                    long onTime = row.getLong("on_time");
                    series.put(CONSIDERED_PREFIX + programId, month, new CountValue(considered));
                    Percentage.ratio(onTime, considered).ifPresent(percentage -> series.put(ON_TIME_PERCENT_PREFIX + programId, month, new PercentValue(percentage)));
                });
        return MonthlyMetric.available(panel(), filter.range(), series.build());
    }
}
