package com.red_escuela.backend.crm.offer.repository;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferFilter;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferSort;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class DiscountOfferGridQuery {

    private static final String FROM = " from discount_offer o where 1 = 1";

    public record Page(List<Long> ids, long total) {
    }

    public record Facets(long total, Map<DiscountOfferStatus, Long> status, Map<DiscountBudgetCategory, Long> category,
                         long overBudget, long withinBudget, Map<Long, Long> requestedBy) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public DiscountOfferGridQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Page page(DiscountOfferFilter filter, Set<Long> studentScope, DiscountOfferSort sort, int page, int size) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = conditions(filter, studentScope, params);
        long total = count(where, params);
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);
        List<Long> ids = jdbc.query("select o.id" + FROM + where + " order by " + sort.column().sql() + " " + sort.direction().sql()
                + " nulls last, o.id desc limit :limit offset :offset", params, (rs, index) -> rs.getLong("id"));
        return new Page(ids, total);
    }

    public Facets facets(DiscountOfferFilter filter, Set<Long> studentScope) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        long total = count(conditions(filter, studentScope, params), params);
        Map<DiscountOfferStatus, Long> status = new EnumMap<>(DiscountOfferStatus.class);
        grouped("o.status", filter.without(DiscountOfferFilter.Column.STATUS), studentScope,
                (value, count) -> status.put(DiscountOfferStatus.valueOf(value), count));
        Map<DiscountBudgetCategory, Long> category = new EnumMap<>(DiscountBudgetCategory.class);
        grouped("o.category", filter.without(DiscountOfferFilter.Column.CATEGORY), studentScope,
                (value, count) -> category.put(DiscountBudgetCategory.valueOf(value), count));
        long[] split = new long[2];
        grouped("o.over_budget", filter.without(DiscountOfferFilter.Column.OVER_BUDGET), studentScope,
                (value, count) -> split[Boolean.parseBoolean(value) ? 0 : 1] = count);
        Map<Long, Long> requestedBy = new LinkedHashMap<>();
        grouped("o.requested_by_person_id", filter.without(DiscountOfferFilter.Column.REQUESTED_BY), studentScope,
                (value, count) -> requestedBy.put(Long.valueOf(value), count));
        return new Facets(total, status, category, split[0], split[1], requestedBy);
    }

    private void grouped(String column, DiscountOfferFilter filter, Set<Long> studentScope, java.util.function.BiConsumer<String, Long> sink) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        jdbc.query("select cast(" + column + " as varchar) as value, count(*) as total" + FROM + conditions(filter, studentScope, params)
                + " group by 1 order by 1", params, rs -> {
            sink.accept(rs.getString("value"), rs.getLong("total"));
        });
    }

    private long count(String where, MapSqlParameterSource params) {
        Long total = jdbc.queryForObject("select count(*)" + FROM + where, params, Long.class);
        return total == null ? 0 : total;
    }

    private static String conditions(DiscountOfferFilter filter, Set<Long> studentScope, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder();
        if (filter.studentId() != null) {
            where.append(" and o.student_id = :studentId");
            params.addValue("studentId", filter.studentId());
        }
        if (studentScope != null) {
            if (studentScope.isEmpty()) {
                where.append(" and 1 = 0");
            } else {
                where.append(" and o.student_id in (:studentScope)");
                params.addValue("studentScope", studentScope);
            }
        }
        if (!filter.categories().isEmpty()) {
            where.append(" and o.category in (:categories)");
            params.addValue("categories", filter.categories().stream().map(Enum::name).toList());
        }
        if (!filter.statuses().isEmpty()) {
            where.append(" and o.status in (:statuses)");
            params.addValue("statuses", filter.statuses().stream().map(Enum::name).toList());
        }
        if (filter.overBudget() != null) {
            where.append(" and o.over_budget = :overBudget");
            params.addValue("overBudget", filter.overBudget());
        }
        if (!filter.requestedByPersonIds().isEmpty()) {
            where.append(" and o.requested_by_person_id in (:requestedBy)");
            params.addValue("requestedBy", filter.requestedByPersonIds());
        }
        if (filter.costFrom() != null) {
            where.append(" and o.estimated_cost >= :costFrom");
            params.addValue("costFrom", filter.costFrom());
        }
        if (filter.costTo() != null) {
            where.append(" and o.estimated_cost <= :costTo");
            params.addValue("costTo", filter.costTo());
        }
        if (filter.requestedFrom() != null) {
            where.append(" and o.requested_at >= :requestedFrom");
            params.addValue("requestedFrom", Timestamp.valueOf(filter.requestedFrom().atStartOfDay()));
        }
        if (filter.requestedTo() != null) {
            where.append(" and o.requested_at < :requestedTo");
            params.addValue("requestedTo", Timestamp.valueOf(filter.requestedTo().plusDays(1).atStartOfDay()));
        }
        return where.toString();
    }
}
