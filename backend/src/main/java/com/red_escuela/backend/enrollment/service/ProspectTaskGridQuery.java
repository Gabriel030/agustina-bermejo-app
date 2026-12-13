package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.MyProspectTaskFilter;
import com.red_escuela.backend.enrollment.dto.MyTaskGridFilter;
import com.red_escuela.backend.enrollment.dto.MyTaskSort;
import com.red_escuela.backend.enrollment.dto.SortDirection;
import com.red_escuela.backend.shared.persistence.LikePatterns;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ProspectTaskGridQuery {

    private static final String FROM = """
             from person_follow_up_task t
             join student s on s.person_id = t.person_id and s.onboarding_status = 'PROSPECTO'
             join person p on p.id = t.person_id
             where t.context = 'ADMISSION' and t.status = 'OPEN' and t.assignee_person_id = :me
            """;

    public record Page(List<Long> taskIds, long total) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public ProspectTaskGridQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Page page(Long me, MyTaskGridFilter filter, MyTaskSort sort, int page, int size, LocalDate today) {
        MapSqlParameterSource params = baseParams(me, today);
        String where = conditions(filter, params);
        Long total = jdbc.queryForObject("select count(*)" + FROM + where, params, Long.class);
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);
        List<Long> ids = jdbc.query("select t.id" + FROM + where + orderBy(sort) + " limit :limit offset :offset", params,
                (rs, index) -> rs.getLong("id"));
        return new Page(ids, total == null ? 0 : total);
    }

    public long total(Long me, MyTaskGridFilter filter, LocalDate today) {
        MapSqlParameterSource params = baseParams(me, today);
        Long total = jdbc.queryForObject("select count(*)" + FROM + conditions(filter, params), params, Long.class);
        return total == null ? 0 : total;
    }

    public Map<MyProspectTaskFilter, Long> dueFacet(Long me, MyTaskGridFilter filter, LocalDate today) {
        MapSqlParameterSource params = baseParams(me, today);
        String where = conditions(filter.withoutDue(), params);
        Map<MyProspectTaskFilter, Long> counts = new EnumMap<>(MyProspectTaskFilter.class);
        jdbc.query("select case when t.due_date < :today then 'OVERDUE' when t.due_date = :today then 'TODAY'"
                + " else 'UPCOMING' end as value, count(*) as total" + FROM + where + " group by 1", params, rs -> {
                    counts.put(MyProspectTaskFilter.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        return counts;
    }

    private static MapSqlParameterSource baseParams(Long me, LocalDate today) {
        return new MapSqlParameterSource().addValue("me", me).addValue("today", Date.valueOf(today));
    }

    private static String conditions(MyTaskGridFilter filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder();
        addTerms(where, params, filter.search(), "q", "t.description", "p.name", "p.last_name");
        addTerms(where, params, filter.description(), "d", "t.description");
        addTerms(where, params, filter.prospectName(), "n", "p.name", "p.last_name");
        if (!filter.due().isEmpty()) {
            where.append(" and (").append(filter.due().stream().map(ProspectTaskGridQuery::dueCondition)
                    .collect(Collectors.joining(" or "))).append(")");
        }
        if (filter.dueFrom() != null) {
            where.append(" and t.due_date >= :dueFrom");
            params.addValue("dueFrom", Date.valueOf(filter.dueFrom()));
        }
        if (filter.dueTo() != null) {
            where.append(" and t.due_date <= :dueTo");
            params.addValue("dueTo", Date.valueOf(filter.dueTo()));
        }
        return where.toString();
    }

    private static String dueCondition(MyProspectTaskFilter due) {
        return switch (due) {
            case OVERDUE -> "t.due_date < :today";
            case TODAY -> "t.due_date = :today";
            case UPCOMING -> "t.due_date > :today";
        };
    }

    private static void addTerms(StringBuilder where, MapSqlParameterSource params, String raw, String prefix,
                                 String... columns) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String[] terms = raw.trim().split("\\s+");
        for (int index = 0; index < terms.length; index++) {
            String key = prefix + index;
            params.addValue(key, LikePatterns.contains(terms[index].toLowerCase(Locale.ROOT)));
            where.append(" and (").append(Arrays.stream(columns)
                    .map(column -> "unaccent(lower(" + column + ")) like unaccent(:" + key + ") escape '\\'")
                    .collect(Collectors.joining(" or "))).append(")");
        }
    }

    private static String orderBy(MyTaskSort sort) {
        String direction = sort.direction().sql();
        String expression = switch (sort.column()) {
            case DUE_DATE -> "t.due_date " + direction;
            case PROSPECT_NAME -> "lower(p.last_name) " + direction + ", lower(p.name) " + direction;
            case DESCRIPTION -> "lower(t.description) " + direction;
            case CREATED_AT -> "t.created_at " + direction;
        };
        return " order by " + expression + ", t.id " + SortDirection.ASC.sql();
    }
}
