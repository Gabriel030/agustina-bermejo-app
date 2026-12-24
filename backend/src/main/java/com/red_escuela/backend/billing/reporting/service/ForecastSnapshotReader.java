package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.reporting.domain.ForecastAssumptions;
import com.red_escuela.backend.billing.reporting.domain.ForecastDeviation;
import com.red_escuela.backend.billing.reporting.domain.ForecastPaidFact;
import com.red_escuela.backend.billing.reporting.domain.MetricFilter;
import com.red_escuela.backend.billing.reporting.domain.MonthRange;
import com.red_escuela.backend.billing.reporting.domain.SavedForecastSnapshot;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class ForecastSnapshotReader {

    private static final String SELECT_SNAPSHOTS = "select s.id, s.currency, s.cutoff_date, s.from_month, s.program_id, s.course_id, s.mora_percent, "
            + "s.drop_percent, s.scheduled_increases, s.total, s.saved_at, trim(p.name || ' ' || coalesce(p.last_name, '')) as saved_by "
            + "from billing_forecast_snapshot s join person p on p.id = s.saved_by_id";
    private static final String CLOSED_MONTHS = "select count(distinct month) as closed_months, min(month) as first_month, max(month) as last_month, "
            + "coalesce(sum(amount), 0) as expected from billing_forecast_snapshot_line where snapshot_id = :snapshotId and month < :currentMonth";

    private final NamedParameterJdbcTemplate jdbc;
    private final ForecastFactsReader factsReader;

    public ForecastSnapshotReader(NamedParameterJdbcTemplate jdbc, ForecastFactsReader factsReader) {
        this.jdbc = jdbc;
        this.factsReader = factsReader;
    }

    public PageResponse<SavedForecastSnapshot> findSnapshotsPage(Currency currency, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        MapSqlParameterSource parameters = new MapSqlParameterSource("currency", currency.name())
                .addValue("limit", boundedSize)
                .addValue("offset", (long) boundedPage * boundedSize);
        List<SavedForecastSnapshot> snapshots = jdbc.query(SELECT_SNAPSHOTS + " where s.currency = :currency order by s.saved_at desc, s.id desc "
                + "limit :limit offset :offset", parameters, (row, index) -> snapshotOf(row));
        Long total = jdbc.queryForObject("select count(*) from billing_forecast_snapshot where currency = :currency", parameters, Long.class);
        return new PageResponse<>(snapshots, boundedPage, boundedSize, total);
    }

    public Optional<SavedForecastSnapshot> findSnapshot(Long snapshotId) {
        return jdbc.query(SELECT_SNAPSHOTS + " where s.id = :snapshotId", new MapSqlParameterSource("snapshotId", snapshotId),
                (row, index) -> snapshotOf(row)).stream().findFirst();
    }

    private SavedForecastSnapshot snapshotOf(ResultSet row) throws SQLException {
        Currency currency = Currency.valueOf(row.getString("currency"));
        Long snapshotId = row.getLong("id");
        Long programId = row.getObject("program_id", Long.class);
        Long courseId = row.getObject("course_id", Long.class);
        ForecastAssumptions assumptions = ForecastAssumptions.ofPoints(row.getBigDecimal("mora_percent"), row.getBigDecimal("drop_percent"),
                row.getBoolean("scheduled_increases"));
        Money total = Money.of(row.getBigDecimal("total"), currency);
        Optional<ForecastDeviation> deviation = deviationOf(snapshotId, currency, programId, courseId);
        return new SavedForecastSnapshot(snapshotId, row.getDate("cutoff_date").toLocalDate(), row.getTimestamp("saved_at").toLocalDateTime(),
                row.getString("saved_by"), programId, courseId, assumptions, total, deviation);
    }

    private Optional<ForecastDeviation> deviationOf(Long snapshotId, Currency currency, Long programId, Long courseId) {
        MapSqlParameterSource parameters = new MapSqlParameterSource("snapshotId", snapshotId)
                .addValue("currentMonth", Date.valueOf(ApplicationTime.currentMonth().atDay(1)));
        ClosedMonths closed = jdbc.queryForObject(CLOSED_MONTHS, parameters, (row, index) -> closedMonthsOf(row));
        if (closed.count() == 0) {
            return Optional.empty();
        }
        MetricFilter filter = new MetricFilter(new MonthRange(closed.first(), closed.last()), currency, programId, courseId, null);
        Money collected = totalOf(factsReader.findPaid(filter), currency);
        return Optional.of(new ForecastDeviation(closed.count(), Money.of(closed.expected(), currency), collected));
    }

    private ClosedMonths closedMonthsOf(ResultSet row) throws SQLException {
        int count = row.getInt("closed_months");
        if (count == 0) {
            return new ClosedMonths(0, null, null, BigDecimal.ZERO);
        }
        return new ClosedMonths(count, YearMonth.from(row.getDate("first_month").toLocalDate()), YearMonth.from(row.getDate("last_month").toLocalDate()),
                row.getBigDecimal("expected"));
    }

    private Money totalOf(List<ForecastPaidFact> paid, Currency currency) {
        Money total = Money.zero(currency);
        for (ForecastPaidFact fact : paid) {
            total = total.plus(fact.amount());
        }
        return total;
    }

    private record ClosedMonths(int count, YearMonth first, YearMonth last, BigDecimal expected) {
    }
}
