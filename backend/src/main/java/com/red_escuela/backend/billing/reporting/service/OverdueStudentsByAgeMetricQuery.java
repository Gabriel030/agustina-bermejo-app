package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.reporting.domain.CollectionsStockCalculator;
import com.red_escuela.backend.billing.reporting.domain.CountValue;
import com.red_escuela.backend.billing.reporting.domain.MetricFilter;
import com.red_escuela.backend.billing.reporting.domain.MetricPanel;
import com.red_escuela.backend.billing.reporting.domain.MetricSeriesBuilder;
import com.red_escuela.backend.billing.reporting.domain.MetricUnit;
import com.red_escuela.backend.billing.reporting.domain.MonthlyMetric;
import com.red_escuela.backend.billing.reporting.domain.OverdueAgeBucket;
import com.red_escuela.backend.billing.reporting.domain.OverdueInvoiceFact;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class OverdueStudentsByAgeMetricQuery implements MetricQuery {

    static final String STUDENTS_PREFIX = "students.";

    private final NamedParameterJdbcTemplate jdbc;

    public OverdueStudentsByAgeMetricQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public MetricPanel panel() {
        return MetricPanel.OVERDUE_STUDENTS_BY_AGE;
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public MonthlyMetric findSeries(MetricFilter filter) {
        LocalDate today = ApplicationTime.today();
        MetricSeriesBuilder series = new MetricSeriesBuilder(filter.range(), filter.currency());
        for (OverdueAgeBucket bucket : OverdueAgeBucket.values()) {
            series.declareLeavingMonthsWithoutDataEmpty(keyOf(bucket), MetricUnit.COUNT);
        }
        YearMonth currentMonth = YearMonth.from(today);
        if (filter.range().contains(currentMonth)) {
            Map<OverdueAgeBucket, Long> students = CollectionsStockCalculator.countStudentsByOldestDebtBucket(today, findOverdueInvoices(filter, today));
            students.forEach((bucket, count) -> series.put(keyOf(bucket), currentMonth, new CountValue(count)));
        }
        return MonthlyMetric.available(panel(), filter.range(), series.build());
    }

    private List<OverdueInvoiceFact> findOverdueInvoices(MetricFilter filter, LocalDate today) {
        InvoiceScope scope = InvoiceScope.of(filter, "i");
        scope.parameters().addValue("today", Date.valueOf(today));
        List<OverdueInvoiceFact> facts = new ArrayList<>();
        jdbc.query("select i.id, a.student_id, i.due_date, i.outstanding_amount "
                        + "from invoice i join student_current_account a on a.id = i.student_current_account_id "
                        + "where i.document_status = 'ISSUED' and i.payment_status = 'OVERDUE' and i.outstanding_amount > 0 and i.due_date < :today"
                        + scope.conditions() + " order by i.id",
                scope.parameters(), row -> {
                    Currency currency = filter.currency();
                    facts.add(new OverdueInvoiceFact(row.getLong("id"), row.getLong("student_id"), row.getDate("due_date").toLocalDate(),
                            Money.of(row.getBigDecimal("outstanding_amount"), currency), Set.of(), Set.of()));
                });
        return facts;
    }

    private static String keyOf(OverdueAgeBucket bucket) {
        return STUDENTS_PREFIX + bucket.name();
    }
}
