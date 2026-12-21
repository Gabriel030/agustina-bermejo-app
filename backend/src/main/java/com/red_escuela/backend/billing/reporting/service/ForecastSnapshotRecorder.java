package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.reporting.domain.ForecastMonthAmount;
import com.red_escuela.backend.billing.reporting.domain.ForecastOfferProjection;
import com.red_escuela.backend.billing.reporting.domain.ForecastResult;
import com.red_escuela.backend.billing.reporting.exception.ForecastSnapshotAlreadySavedException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Component
public class ForecastSnapshotRecorder {

    private static final String SNAPSHOT_EXISTS = "select exists (select 1 from billing_forecast_snapshot where currency = :currency "
            + "and from_month = :fromMonth and program_id is not distinct from cast(:programId as bigint) and course_id is not distinct from cast(:courseId as bigint))";
    private static final String INSERT_SNAPSHOT = "insert into billing_forecast_snapshot (currency, cutoff_date, from_month, months, program_id, course_id, "
            + "mora_percent, drop_percent, scheduled_increases, total, saved_by_id, saved_at) values (:currency, :cutoffDate, :fromMonth, :months, "
            + ":programId, :courseId, :moraPercent, :dropPercent, :scheduledIncreases, :total, :savedById, :savedAt) returning id";
    private static final String INSERT_LINE = "insert into billing_forecast_snapshot_line (snapshot_id, layer, month, amount) "
            + "values (:snapshotId, :layer, :month, :amount)";
    private static final String INSERT_OFFER = "insert into billing_forecast_snapshot_offer (snapshot_id, offer_type, offer_id, offer_name, projected) "
            + "values (:snapshotId, :offerType, :offerId, :offerName, :projected)";

    private final NamedParameterJdbcTemplate jdbc;

    public ForecastSnapshotRecorder(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public Long recordForecastSnapshot(ForecastResult forecast, Long programId, Long courseId, Long savedById, LocalDateTime savedAt) {
        YearMonth cutoffMonth = YearMonth.from(forecast.cutoff());
        MapSqlParameterSource scope = new MapSqlParameterSource()
                .addValue("currency", forecast.currency().name())
                .addValue("fromMonth", Date.valueOf(cutoffMonth.atDay(1)))
                .addValue("programId", programId)
                .addValue("courseId", courseId);
        if (Boolean.TRUE.equals(jdbc.queryForObject(SNAPSHOT_EXISTS, scope, Boolean.class))) {
            throw ForecastSnapshotAlreadySavedException.of(forecast.currency(), cutoffMonth);
        }
        Long snapshotId = insertHeader(forecast, scope, savedById, savedAt);
        jdbc.batchUpdate(INSERT_LINE, lineParameters(snapshotId, forecast).toArray(SqlParameterSource[]::new));
        jdbc.batchUpdate(INSERT_OFFER, offerParameters(snapshotId, forecast).toArray(SqlParameterSource[]::new));
        return snapshotId;
    }

    private Long insertHeader(ForecastResult forecast, MapSqlParameterSource scope, Long savedById, LocalDateTime savedAt) {
        MapSqlParameterSource header = new MapSqlParameterSource()
                .addValues(scope.getValues())
                .addValue("cutoffDate", Date.valueOf(forecast.cutoff()))
                .addValue("months", forecast.months().size())
                .addValue("moraPercent", forecast.assumptions().moraPercent().points())
                .addValue("dropPercent", forecast.assumptions().dropPercent().points())
                .addValue("scheduledIncreases", forecast.assumptions().scheduledIncreases())
                .addValue("total", forecast.total().amount())
                .addValue("savedById", savedById)
                .addValue("savedAt", Timestamp.valueOf(savedAt));
        try {
            return jdbc.queryForObject(INSERT_SNAPSHOT, header, Long.class);
        } catch (DuplicateKeyException duplicate) {
            throw ForecastSnapshotAlreadySavedException.of(forecast.currency(), YearMonth.from(forecast.cutoff()), duplicate);
        }
    }

    private List<MapSqlParameterSource> lineParameters(Long snapshotId, ForecastResult forecast) {
        List<MapSqlParameterSource> lines = new ArrayList<>();
        lines.addAll(layerLines(snapshotId, "PAID", forecast.paid()));
        lines.addAll(layerLines(snapshotId, "ISSUED", forecast.issued()));
        lines.addAll(layerLines(snapshotId, "PROJECTED", forecast.projected()));
        return lines;
    }

    private List<MapSqlParameterSource> layerLines(Long snapshotId, String layer, List<ForecastMonthAmount> series) {
        List<MapSqlParameterSource> lines = new ArrayList<>();
        for (ForecastMonthAmount monthAmount : series) {
            lines.add(new MapSqlParameterSource()
                    .addValue("snapshotId", snapshotId)
                    .addValue("layer", layer)
                    .addValue("month", Date.valueOf(monthAmount.month().atDay(1)))
                    .addValue("amount", monthAmount.amount().amount()));
        }
        return lines;
    }

    private List<MapSqlParameterSource> offerParameters(Long snapshotId, ForecastResult forecast) {
        List<MapSqlParameterSource> offers = new ArrayList<>();
        for (ForecastOfferProjection projection : forecast.byOffer()) {
            offers.add(new MapSqlParameterSource()
                    .addValue("snapshotId", snapshotId)
                    .addValue("offerType", projection.offer().type().name())
                    .addValue("offerId", projection.offer().id())
                    .addValue("offerName", projection.offer().name())
                    .addValue("projected", projection.projected().amount()));
        }
        return offers;
    }
}
