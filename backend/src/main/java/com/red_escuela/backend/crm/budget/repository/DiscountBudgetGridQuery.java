package com.red_escuela.backend.crm.budget.repository;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetFilter;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetSort;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetTotals;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Component
@Transactional(readOnly = true)
public class DiscountBudgetGridQuery {

    private static final String SELECT = """
            select b.id, b.budget_line, b.period_year, b.period_start, b.period_end, b.limit_amount,
                   b.currency, b.version, b.created_by_person_id, b.created_at,
                   coalesce(t.reserved, 0) as reserved, coalesce(t.consumed, 0) as consumed,
                   coalesce(t.exceeded, 0) as exceeded, coalesce(t.exception_held, 0) as exception_held
              from discount_budget b
              left join
            """ + DiscountBudgetTotalsQuery.AGGREGATES + " t on t.budget_id = b.id where 1 = 1";

    private static final String PLAIN_FROM = " from discount_budget b where 1 = 1";

    public record Row(Long id, DiscountBudgetLine line, int year, LocalDate periodStart,
                      LocalDate periodEnd, DiscountBudgetTotals totals, long version, Long createdByPersonId,
                      LocalDateTime createdAt) {
    }

    public record Page(List<Row> rows, long total) {
    }

    public record Facets(long total, Map<DiscountBudgetLine, Long> line, Map<Integer, Long> year) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public DiscountBudgetGridQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Page page(DiscountBudgetFilter filter, DiscountBudgetSort sort, int page, int size) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = conditions(filter, params);
        long total = count(where, params);
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);
        List<Row> rows = jdbc.query(SELECT + where + " order by " + sort.column().orderBy(sort.direction())
                + ", b.id desc limit :limit offset :offset", params, (rs, index) -> {
                    Money limit = Money.of(rs.getBigDecimal("limit_amount"), Currency.valueOf(rs.getString("currency")));
                    return new Row(rs.getLong("id"), DiscountBudgetLine.valueOf(rs.getString("budget_line")),
                            rs.getInt("period_year"),
                            rs.getObject("period_start", LocalDate.class), rs.getObject("period_end", LocalDate.class),
                            DiscountBudgetTotalsQuery.totals(limit, rs.getBigDecimal("reserved"),
                                    rs.getBigDecimal("consumed"), rs.getBigDecimal("exceeded"),
                                    rs.getBigDecimal("exception_held")),
                            rs.getLong("version"), rs.getLong("created_by_person_id"),
                            rs.getObject("created_at", LocalDateTime.class));
                });
        return new Page(rows, total);
    }

    public Facets facets(DiscountBudgetFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        long total = count(conditions(filter, params), params);
        Map<DiscountBudgetLine, Long> line = new EnumMap<>(DiscountBudgetLine.class);
        MapSqlParameterSource lineParams = new MapSqlParameterSource();
        jdbc.query("select b.budget_line as value, count(*) as total" + PLAIN_FROM
                + conditions(filter.without(DiscountBudgetFilter.Column.LINE), lineParams) + " group by 1",
                lineParams, rs -> {
                    line.put(DiscountBudgetLine.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        return new Facets(total, line,
                intFacet("b.period_year", filter.without(DiscountBudgetFilter.Column.YEAR)));
    }

    private Map<Integer, Long> intFacet(String column, DiscountBudgetFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        Map<Integer, Long> counts = new TreeMap<>();
        jdbc.query("select " + column + " as value, count(*) as total" + PLAIN_FROM + conditions(filter, params)
                + " group by 1", params, rs -> {
                    counts.put(rs.getInt("value"), rs.getLong("total"));
                });
        return counts;
    }

    private long count(String where, MapSqlParameterSource params) {
        Long total = jdbc.queryForObject("select count(*)" + PLAIN_FROM + where, params, Long.class);
        return total == null ? 0 : total;
    }

    private static String conditions(DiscountBudgetFilter filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder();
        if (!filter.lines().isEmpty()) {
            where.append(" and b.budget_line in (:lines)");
            params.addValue("lines", filter.lines().stream().map(Enum::name).toList());
        }
        if (!filter.years().isEmpty()) {
            where.append(" and b.period_year in (:years)");
            params.addValue("years", filter.years());
        }
        if (filter.limitFrom() != null) {
            where.append(" and b.limit_amount >= :limitFrom");
            params.addValue("limitFrom", filter.limitFrom());
        }
        if (filter.limitTo() != null) {
            where.append(" and b.limit_amount <= :limitTo");
            params.addValue("limitTo", filter.limitTo());
        }
        return where.toString();
    }
}
