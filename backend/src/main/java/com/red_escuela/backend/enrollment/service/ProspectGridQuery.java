package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectDocumentationBucket;
import com.red_escuela.backend.enrollment.dto.ProspectGridFilter;
import com.red_escuela.backend.enrollment.dto.ProspectLastContactBucket;
import com.red_escuela.backend.enrollment.dto.ProspectNextTaskBucket;
import com.red_escuela.backend.enrollment.dto.ProspectSort;
import com.red_escuela.backend.enrollment.dto.SortDirection;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.shared.persistence.LikePatterns;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ProspectGridQuery {

    private static final String FROM = """
             from student s
             join person p on p.id = s.person_id
             left join prospect_follow_up f on f.student_id = s.id
             left join person ap on ap.id = f.assigned_person_id
             left join lateral (select max(n.created_at) as last_at from person_contact_note n
                                where n.person_id = s.person_id and n.context = 'ADMISSION') c on true
             left join lateral (select min(k.due_date) as next_due from person_follow_up_task k
                                where k.person_id = s.person_id and k.context = 'ADMISSION' and k.status = 'OPEN') t on true
             where (s.onboarding_status = 'PROSPECTO' or f.stage in ('APPLICATION_SUBMITTED', 'ENROLLED'))
            """;

    private static final String STAGE_RANK = "case coalesce(f.stage, 'NEW') when 'NEW' then 0 when 'CONTACTED' then 1"
            + " when 'MEETING' then 2 when 'DOCUMENTATION' then 3 when 'APPLICATION_SUBMITTED' then 4"
            + " when 'ENROLLED' then 5 else 6 end";

    private static final String LAST_CONTACT_BUCKET = "case when c.last_at is null then 'NEVER'"
            + " when c.last_at >= :cutoff3 then 'WITHIN_3_DAYS' when c.last_at >= :cutoff7 then 'BETWEEN_3_AND_7_DAYS'"
            + " else 'OVER_7_DAYS' end";

    private static final String NEXT_TASK_BUCKET = "case when t.next_due is null then 'NONE'"
            + " when t.next_due < :today then 'OVERDUE' when t.next_due = :today then 'TODAY' else 'UPCOMING' end";

    private static final String DOCUMENTATION_BUCKET = "case when (select count(distinct d.type) from student_document d"
            + " where d.student_id = s.id) >= :requiredDocuments then 'COMPLETE' else 'INCOMPLETE' end";

    public record Row(Long studentId, Long personId, String firstName, String lastName, String email, String phoneNumber,
                      Boolean emailVerified, LocalDateTime registeredAt, LocalDateTime lastContactAt,
                      LocalDate nextTaskDueDate) {
    }

    public record Page(List<Row> rows, long total) {
    }

    public record AssigneeCount(Long personId, long count) {
    }

    public record Facets(long total, Map<ProspectStage, Long> stage, Map<ProspectSource, Long> source, long withoutSource,
                         List<AssigneeCount> assignee, long unassigned, boolean assigneeTruncated,
                         Map<ProspectLastContactBucket, Long> lastContact,
                         Map<ProspectNextTaskBucket, Long> nextTask,
                         Map<ProspectDocumentationBucket, Long> documentation) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    public ProspectGridQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Page page(ProspectGridFilter filter, ProspectSort sort, int page, int size, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        String where = conditions(filter, params);
        long total = count(where, params);
        params.addValue("limit", size);
        params.addValue("offset", (long) page * size);
        List<Row> rows = jdbc.query("select s.id as student_id, s.person_id, p.name, p.last_name, p.email, p.phone_number,"
                        + " p.email_verified, s.registered_at, c.last_at, t.next_due" + FROM + where + orderBy(sort)
                        + " limit :limit offset :offset", params,
                (rs, index) -> new Row(rs.getLong("student_id"), rs.getLong("person_id"), rs.getString("name"),
                        rs.getString("last_name"), rs.getString("email"), rs.getString("phone_number"),
                        (Boolean) rs.getObject("email_verified"), rs.getObject("registered_at", LocalDateTime.class),
                        rs.getObject("last_at", LocalDateTime.class), rs.getObject("next_due", LocalDate.class)));
        return new Page(rows, total);
    }

    public Facets facets(ProspectGridFilter filter, String assigneeQuery, int assigneeLimit, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        long total = count(conditions(filter, params), params);
        return new Facets(total, stageFacet(filter, now), sourceFacet(filter, now), withoutSourceCount(filter, now),
                assigneeFacet(filter, assigneeQuery, assigneeLimit, now), unassignedCount(filter, now),
                assigneeFacetTruncated(filter, assigneeQuery, assigneeLimit, now), lastContactFacet(filter, now),
                nextTaskFacet(filter, now), documentationFacet(filter, now));
    }

    private Map<ProspectStage, Long> stageFacet(ProspectGridFilter filter, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        String where = conditions(filter.without(ProspectGridFilter.Column.STAGE), params);
        Map<ProspectStage, Long> counts = new java.util.EnumMap<>(ProspectStage.class);
        jdbc.query("select coalesce(f.stage, 'NEW') as value, count(*) as total" + FROM + where + " group by 1", params,
                rs -> {
                    counts.put(ProspectStage.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        return counts;
    }

    private Map<ProspectSource, Long> sourceFacet(ProspectGridFilter filter, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        String where = conditions(filter.without(ProspectGridFilter.Column.SOURCE), params);
        Map<ProspectSource, Long> counts = new java.util.EnumMap<>(ProspectSource.class);
        jdbc.query("select f.source as value, count(*) as total" + FROM + where + " and f.source is not null group by 1",
                params, rs -> {
                    counts.put(ProspectSource.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        return counts;
    }

    private long withoutSourceCount(ProspectGridFilter filter, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        return count(conditions(filter.without(ProspectGridFilter.Column.SOURCE), params) + " and f.source is null", params);
    }

    private long unassignedCount(ProspectGridFilter filter, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        return count(conditions(filter.without(ProspectGridFilter.Column.ASSIGNEE), params)
                + " and f.assigned_person_id is null", params);
    }

    private List<AssigneeCount> assigneeFacet(ProspectGridFilter filter, String assigneeQuery, int limit, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        StringBuilder where = new StringBuilder(conditions(filter.without(ProspectGridFilter.Column.ASSIGNEE), params));
        where.append(" and f.assigned_person_id is not null");
        addTerms(where, params, assigneeQuery, "aq", "ap.name", "ap.last_name");
        params.addValue("assigneeLimit", limit);
        List<AssigneeCount> counts = new ArrayList<>(jdbc.query("select f.assigned_person_id as value, count(*) as total"
                + FROM + where + " group by f.assigned_person_id order by total desc, f.assigned_person_id"
                + " limit :assigneeLimit", params, (rs, index) -> new AssigneeCount(rs.getLong("value"), rs.getLong("total"))));
        for (Long selected : filter.assignedPersonIds()) {
            if (counts.stream().noneMatch(entry -> selected.equals(entry.personId())) && counts.size() < limit) {
                counts.add(new AssigneeCount(selected, 0));
            }
        }
        return counts;
    }

    private boolean assigneeFacetTruncated(ProspectGridFilter filter, String assigneeQuery, int limit, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        StringBuilder where = new StringBuilder(conditions(filter.without(ProspectGridFilter.Column.ASSIGNEE), params));
        where.append(" and f.assigned_person_id is not null");
        addTerms(where, params, assigneeQuery, "aq", "ap.name", "ap.last_name");
        Long distinct = jdbc.queryForObject("select count(distinct f.assigned_person_id)" + FROM + where, params, Long.class);
        return distinct != null && distinct > limit;
    }

    private Map<ProspectLastContactBucket, Long> lastContactFacet(ProspectGridFilter filter, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        String where = conditions(filter.without(ProspectGridFilter.Column.LAST_CONTACT), params);
        Map<ProspectLastContactBucket, Long> counts = new java.util.EnumMap<>(ProspectLastContactBucket.class);
        jdbc.query("select " + LAST_CONTACT_BUCKET + " as value, count(*) as total" + FROM + where + " group by 1", params,
                rs -> {
                    counts.put(ProspectLastContactBucket.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        return counts;
    }

    private Map<ProspectNextTaskBucket, Long> nextTaskFacet(ProspectGridFilter filter, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        String where = conditions(filter.without(ProspectGridFilter.Column.NEXT_TASK), params);
        Map<ProspectNextTaskBucket, Long> counts = new java.util.EnumMap<>(ProspectNextTaskBucket.class);
        jdbc.query("select " + NEXT_TASK_BUCKET + " as value, count(*) as total" + FROM + where + " group by 1", params,
                rs -> {
                    counts.put(ProspectNextTaskBucket.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        return counts;
    }

    private Map<ProspectDocumentationBucket, Long> documentationFacet(ProspectGridFilter filter, LocalDateTime now) {
        MapSqlParameterSource params = baseParams(now);
        String where = conditions(filter.without(ProspectGridFilter.Column.DOCUMENTATION), params);
        Map<ProspectDocumentationBucket, Long> counts = new java.util.EnumMap<>(ProspectDocumentationBucket.class);
        jdbc.query("select " + DOCUMENTATION_BUCKET + " as value, count(*) as total" + FROM + where + " group by 1", params,
                rs -> {
                    counts.put(ProspectDocumentationBucket.valueOf(rs.getString("value")), rs.getLong("total"));
                });
        return counts;
    }

    private long count(String where, MapSqlParameterSource params) {
        Long total = jdbc.queryForObject("select count(*)" + FROM + where, params, Long.class);
        return total == null ? 0 : total;
    }

    private static MapSqlParameterSource baseParams(LocalDateTime now) {
        return new MapSqlParameterSource()
                .addValue("cutoff3", Timestamp.valueOf(now.minusDays(3)))
                .addValue("cutoff7", Timestamp.valueOf(now.minusDays(7)))
                .addValue("today", java.sql.Date.valueOf(now.toLocalDate()))
                .addValue("requiredDocuments", DocumentType.values().length);
    }

    private static String conditions(ProspectGridFilter filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder();
        addTerms(where, params, filter.search(), "q", "p.name", "p.last_name", "p.email");
        addTerms(where, params, filter.name(), "n", "p.name", "p.last_name");
        addTerms(where, params, filter.email(), "e", "p.email");
        if (!filter.stages().isEmpty()) {
            where.append(" and coalesce(f.stage, 'NEW') in (:stages)");
            params.addValue("stages", names(filter.stages()));
        }
        if (!filter.sources().isEmpty() || filter.withoutSource()) {
            List<String> parts = new ArrayList<>();
            if (!filter.sources().isEmpty()) {
                parts.add("f.source in (:sources)");
                params.addValue("sources", names(filter.sources()));
            }
            if (filter.withoutSource()) {
                parts.add("f.source is null");
            }
            where.append(" and (").append(String.join(" or ", parts)).append(")");
        }
        if (!filter.assignedPersonIds().isEmpty() || filter.unassigned()) {
            List<String> parts = new ArrayList<>();
            if (!filter.assignedPersonIds().isEmpty()) {
                parts.add("f.assigned_person_id in (:assignees)");
                params.addValue("assignees", filter.assignedPersonIds());
            }
            if (filter.unassigned()) {
                parts.add("f.assigned_person_id is null");
            }
            where.append(" and (").append(String.join(" or ", parts)).append(")");
        }
        if (!filter.lastContact().isEmpty()) {
            where.append(" and (").append(filter.lastContact().stream().map(ProspectGridQuery::bucketCondition)
                    .collect(Collectors.joining(" or "))).append(")");
        }
        if (!filter.nextTask().isEmpty()) {
            where.append(" and (").append(NEXT_TASK_BUCKET).append(") in (:nextTask)");
            params.addValue("nextTask", names(filter.nextTask()));
        }
        if (!filter.documentation().isEmpty()) {
            where.append(" and (").append(DOCUMENTATION_BUCKET).append(") in (:documentation)");
            params.addValue("documentation", names(filter.documentation()));
        }
        if (filter.registeredFrom() != null) {
            where.append(" and s.registered_at >= :registeredFrom");
            params.addValue("registeredFrom", Timestamp.valueOf(filter.registeredFrom().atStartOfDay()));
        }
        if (filter.registeredTo() != null) {
            where.append(" and s.registered_at < :registeredTo");
            params.addValue("registeredTo", Timestamp.valueOf(filter.registeredTo().plusDays(1).atStartOfDay()));
        }
        return where.toString();
    }

    private static String bucketCondition(ProspectLastContactBucket bucket) {
        return switch (bucket) {
            case NEVER -> "c.last_at is null";
            case WITHIN_3_DAYS -> "c.last_at >= :cutoff3";
            case BETWEEN_3_AND_7_DAYS -> "(c.last_at < :cutoff3 and c.last_at >= :cutoff7)";
            case OVER_7_DAYS -> "c.last_at < :cutoff7";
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

    private static List<String> names(java.util.Collection<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).toList();
    }

    private static String orderBy(ProspectSort sort) {
        String direction = sort.direction().sql();
        String nullsLast = " " + direction + " nulls last";
        String expression = switch (sort.column()) {
            case NAME -> "lower(p.last_name) " + direction + ", lower(p.name) " + direction;
            case EMAIL -> "lower(p.email) " + direction;
            case REGISTERED_AT -> "s.registered_at" + nullsLast;
            case STAGE -> STAGE_RANK + " " + direction;
            case SOURCE -> "f.source" + nullsLast;
            case ASSIGNEE -> "lower(ap.last_name)" + nullsLast + ", lower(ap.name)" + nullsLast;
            case LAST_CONTACT_AT -> "c.last_at" + nullsLast;
            case NEXT_TASK_DUE_DATE -> "t.next_due" + nullsLast;
        };
        return " order by " + expression + ", s.id " + SortDirection.ASC.sql();
    }
}
