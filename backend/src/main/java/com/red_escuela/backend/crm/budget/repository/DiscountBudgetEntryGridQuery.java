package com.red_escuela.backend.crm.budget.repository;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntrySort;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.shared.persistence.LikePatterns;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class DiscountBudgetEntryGridQuery {

    private static final String FROM = " from discount_budget_entry e where e.budget_id = :budgetId";

    public record Row(Long id, DiscountBudgetEntryType type, boolean exception, BigDecimal amount, String reason,
                      Long createdByPersonId, LocalDateTime createdAt) {
    }

    public record Page(List<Row> rows, long total) {
    }

    public record Facets(long total, Map<DiscountBudgetEntryType, Long> type, long exceptional, long ordinary) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public DiscountBudgetEntryGridQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Page page(Long budgetId, DiscountBudgetEntryFilter filter, DiscountBudgetEntrySort sort, int page, int size) {
        MapSqlParameterSource params = new MapSqlParameterSource("budgetId", budgetId);
        String where = conditions(filter, params);
        long total = count(where, params);
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);
        List<Row> rows = jdbc.query("select e.id, e.type, e.is_exception, e.amount, e.reason, e.created_by_person_id,"
                + " e.created_at" + FROM + where + " order by " + sort.column().sql() + " " + sort.direction().sql()
                + ", e.id desc limit :limit offset :offset", params,
                (rs, index) -> new Row(rs.getLong("id"), DiscountBudgetEntryType.valueOf(rs.getString("type")),
                        rs.getBoolean("is_exception"), rs.getBigDecimal("amount"), rs.getString("reason"),
                        rs.getLong("created_by_person_id"), rs.getObject("created_at", LocalDateTime.class)));
        return new Page(rows, total);
    }

    public Facets facets(Long budgetId, DiscountBudgetEntryFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource("budgetId", budgetId);
        long total = count(conditions(filter, params), params);
        Map<DiscountBudgetEntryType, Long> type = new EnumMap<>(DiscountBudgetEntryType.class);
        MapSqlParameterSource typeParams = new MapSqlParameterSource("budgetId", budgetId);
        jdbc.query("select e.type as value, count(*) as total" + FROM
                + conditions(filter.without(DiscountBudgetEntryFilter.Column.TYPE), typeParams) + " group by 1",
                typeParams, rs -> {
                    type.put(DiscountBudgetEntryType.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        MapSqlParameterSource exceptionParams = new MapSqlParameterSource("budgetId", budgetId);
        long[] split = new long[2];
        jdbc.query("select e.is_exception as value, count(*) as total" + FROM
                + conditions(filter.without(DiscountBudgetEntryFilter.Column.EXCEPTION), exceptionParams)
                + " group by 1", exceptionParams, rs -> {
                    split[rs.getBoolean("value") ? 0 : 1] = rs.getLong("total");
                });
        return new Facets(total, type, split[0], split[1]);
    }

    private long count(String where, MapSqlParameterSource params) {
        Long total = jdbc.queryForObject("select count(*)" + FROM + where, params, Long.class);
        return total == null ? 0 : total;
    }

    private static String conditions(DiscountBudgetEntryFilter filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder();
        if (!filter.types().isEmpty()) {
            where.append(" and e.type in (:types)");
            params.addValue("types", filter.types().stream().map(Enum::name).toList());
        }
        if (filter.exception() != null) {
            where.append(" and e.is_exception = :exception");
            params.addValue("exception", filter.exception());
        }
        if (filter.reason() != null && !filter.reason().isBlank()) {
            where.append(" and unaccent(lower(e.reason)) like unaccent(:reason) escape '\\'");
            params.addValue("reason", LikePatterns.contains(filter.reason().trim().toLowerCase(Locale.ROOT)));
        }
        if (filter.createdFrom() != null) {
            where.append(" and e.created_at >= :createdFrom");
            params.addValue("createdFrom", Timestamp.valueOf(filter.createdFrom().atStartOfDay()));
        }
        if (filter.createdTo() != null) {
            where.append(" and e.created_at < :createdTo");
            params.addValue("createdTo", Timestamp.valueOf(filter.createdTo().plusDays(1).atStartOfDay()));
        }
        return where.toString();
    }
}
