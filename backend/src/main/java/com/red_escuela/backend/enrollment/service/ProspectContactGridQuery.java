package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectContactGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectContactSort;
import com.red_escuela.backend.enrollment.dto.SortDirection;
import com.red_escuela.backend.enrollment.entity.ContactType;
import com.red_escuela.backend.shared.persistence.LikePatterns;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ProspectContactGridQuery {

    private static final String FROM = """
             from person_contact_note n
             join student s on s.person_id = n.person_id
             join person p on p.id = s.person_id
             left join person au on au.id = n.author_person_id
             left join prospect_follow_up f on f.student_id = s.id
             where n.context = 'ADMISSION'
               and (s.onboarding_status = 'PROSPECTO' or f.stage in ('APPLICATION_SUBMITTED', 'ENROLLED'))
            """;

    public record Row(Long id, Long studentId, Long personId, ContactType type, String note, Long authorPersonId,
                      LocalDateTime createdAt) {
    }

    public record Page(List<Row> rows, long total) {
    }

    public record AuthorCount(Long personId, long count) {
    }

    public record Facets(long total, Map<ContactType, Long> type, List<AuthorCount> author, long system,
                         boolean authorTruncated) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public ProspectContactGridQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Page page(ProspectContactGridFilter filter, ProspectContactSort sort, int page, int size) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = conditions(filter, params);
        long total = count(where, params);
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);
        List<Row> rows = jdbc.query("select n.id, s.id as student_id, s.person_id, n.type, n.note, n.author_person_id,"
                        + " n.created_at" + FROM + where + orderBy(sort) + " limit :limit offset :offset", params,
                (rs, index) -> new Row(rs.getLong("id"), rs.getLong("student_id"), rs.getLong("person_id"),
                        ContactType.valueOf(rs.getString("type")), rs.getString("note"),
                        (Long) rs.getObject("author_person_id"), rs.getObject("created_at", LocalDateTime.class)));
        return new Page(rows, total);
    }

    public Facets facets(ProspectContactGridFilter filter, String authorQuery, int authorLimit) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        long total = count(conditions(filter, params), params);
        return new Facets(total, typeFacet(filter), authorFacet(filter, authorQuery, authorLimit), systemCount(filter),
                authorFacetTruncated(filter, authorQuery, authorLimit));
    }

    private Map<ContactType, Long> typeFacet(ProspectContactGridFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = conditions(filter.without(ProspectContactGridFilter.Column.TYPE), params);
        Map<ContactType, Long> counts = new EnumMap<>(ContactType.class);
        jdbc.query("select n.type as value, count(*) as total" + FROM + where + " group by 1", params, rs -> {
            counts.put(ContactType.valueOf(rs.getString("value")), rs.getLong("total"));
        });
        return counts;
    }

    private long systemCount(ProspectContactGridFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        return count(conditions(filter.without(ProspectContactGridFilter.Column.AUTHOR), params)
                + " and n.author_person_id is null", params);
    }

    private List<AuthorCount> authorFacet(ProspectContactGridFilter filter, String authorQuery, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder where = new StringBuilder(conditions(filter.without(ProspectContactGridFilter.Column.AUTHOR), params));
        where.append(" and n.author_person_id is not null");
        addTerms(where, params, authorQuery, "aq", "au.name", "au.last_name");
        params.addValue("authorLimit", limit);
        List<AuthorCount> counts = new ArrayList<>(jdbc.query("select n.author_person_id as value, count(*) as total" + FROM
                + where + " group by n.author_person_id order by total desc, n.author_person_id limit :authorLimit", params,
                (rs, index) -> new AuthorCount(rs.getLong("value"), rs.getLong("total"))));
        for (Long selected : filter.authorPersonIds()) {
            if (counts.stream().noneMatch(entry -> selected.equals(entry.personId())) && counts.size() < limit) {
                counts.add(new AuthorCount(selected, 0));
            }
        }
        return counts;
    }

    private boolean authorFacetTruncated(ProspectContactGridFilter filter, String authorQuery, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder where = new StringBuilder(conditions(filter.without(ProspectContactGridFilter.Column.AUTHOR), params));
        where.append(" and n.author_person_id is not null");
        addTerms(where, params, authorQuery, "aq", "au.name", "au.last_name");
        Long distinct = jdbc.queryForObject("select count(distinct n.author_person_id)" + FROM + where, params, Long.class);
        return distinct != null && distinct > limit;
    }

    private long count(String where, MapSqlParameterSource params) {
        Long total = jdbc.queryForObject("select count(*)" + FROM + where, params, Long.class);
        return total == null ? 0 : total;
    }

    private static String conditions(ProspectContactGridFilter filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder();
        addSearch(where, params, filter.search());
        addTerms(where, params, filter.prospectName(), "n", "p.name", "p.last_name");
        addTerms(where, params, filter.note(), "t", "n.note");
        if (!filter.types().isEmpty()) {
            where.append(" and n.type in (:types)");
            params.addValue("types", filter.types().stream().map(Enum::name).toList());
        }
        if (!filter.authorPersonIds().isEmpty() || filter.systemAuthored()) {
            List<String> parts = new ArrayList<>();
            if (!filter.authorPersonIds().isEmpty()) {
                parts.add("n.author_person_id in (:authors)");
                params.addValue("authors", filter.authorPersonIds());
            }
            if (filter.systemAuthored()) {
                parts.add("n.author_person_id is null");
            }
            where.append(" and (").append(String.join(" or ", parts)).append(")");
        }
        if (filter.createdFrom() != null) {
            where.append(" and n.created_at >= :createdFrom");
            params.addValue("createdFrom", Timestamp.valueOf(filter.createdFrom().atStartOfDay()));
        }
        if (filter.createdTo() != null) {
            where.append(" and n.created_at < :createdTo");
            params.addValue("createdTo", Timestamp.valueOf(filter.createdTo().plusDays(1).atStartOfDay()));
        }
        return where.toString();
    }

    private static void addSearch(StringBuilder where, MapSqlParameterSource params, String raw) {
        addTerms(where, params, raw, "q", "p.name", "p.last_name", "n.note");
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

    private static String orderBy(ProspectContactSort sort) {
        String direction = sort.direction().sql();
        String nullsLast = " " + direction + " nulls last";
        String expression = switch (sort.column()) {
            case PROSPECT_NAME -> "lower(p.last_name) " + direction + ", lower(p.name) " + direction;
            case TYPE -> "n.type " + direction;
            case NOTE -> "lower(n.note) " + direction;
            case AUTHOR -> "lower(au.last_name)" + nullsLast + ", lower(au.name)" + nullsLast;
            case CREATED_AT -> "n.created_at " + direction;
        };
        return " order by " + expression + ", n.id " + SortDirection.ASC.sql();
    }
}
