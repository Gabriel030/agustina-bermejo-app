package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.debtblock.service.StudentDebtBlockFinder;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementPageQuery;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortDirection;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortField;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementStanding;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementCountsResponse;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementItemResponse;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementPageResponse;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.pagination.PageResponse;
import com.red_escuela.backend.shared.persistence.LikePatterns;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class AccountStatementReader {

    private static final String ACTIVE_COURSE_STATUSES = "'ENROLLED', 'IN_PROGRESS'";
    private static final String ACTIVE_PROGRAM_STATUSES = "'ENROLLED', 'PAUSED'";
    private static final long NO_STUDENT = -1L;

    private static final String CANDIDATES_QUERY = """
            select distinct a.student_id
            from invoice i
            join student_current_account a on a.id = i.student_current_account_id
            where i.payment_status = 'OVERDUE'
            """;

    private static final String BASE = """
            with overdue as (
                select a.student_id, i.id as invoice_id, i.currency, i.due_date, greatest(i.outstanding_amount, 0) as outstanding
                from invoice i
                join student_current_account a on a.id = i.student_current_account_id
                where i.payment_status = 'OVERDUE'
            ), debt_by_currency as (
                select o.student_id, o.currency, sum(o.outstanding) as total_debt
                from overdue o
                group by o.student_id, o.currency
            ), main_debt as (
                select distinct on (d.student_id) d.student_id, d.currency, d.total_debt
                from debt_by_currency d
                order by d.student_id, d.total_debt desc, d.currency
            ), overdue_count as (
                select o.student_id, count(*) as installments
                from overdue o
                group by o.student_id
            ), oldest_overdue as (
                select distinct on (o.student_id) o.student_id, o.invoice_id
                from overdue o
                order by o.student_id, o.due_date, o.invoice_id
            ), oldest_overdue_career as (
                select od.student_id, coalesce(c.name, p.name) as career_name
                from oldest_overdue od
                left join lateral (
                    select l.course_enrollment_id, l.program_enrollment_id
                    from invoice_line l
                    where l.invoice_id = od.invoice_id and (l.course_enrollment_id is not null or l.program_enrollment_id is not null)
                    order by l.line_number
                    limit 1
                ) ln on true
                left join course_enrollment ce on ce.id = ln.course_enrollment_id
                left join course c on c.id = ce.course_id
                left join program_enrollment pe on pe.id = ln.program_enrollment_id
                left join program p on p.id = pe.program_id
            ), active_enrollment as (
                select ce.student_id, c.name as career_name, ce.enrollment_date as enrolled_at, ce.id as enrollment_id, 0 as source
                from course_enrollment ce join course c on c.id = ce.course_id
                where ce.status in (""" + ACTIVE_COURSE_STATUSES + """
                )
                union all
                select pe.student_id, p.name, pe.enrollment_date, pe.id, 1
                from program_enrollment pe join program p on p.id = pe.program_id
                where pe.status in (""" + ACTIVE_PROGRAM_STATUSES + """
                )
            ), latest_active_career as (
                select distinct on (ae.student_id) ae.student_id, ae.career_name
                from active_enrollment ae
                order by ae.student_id, ae.enrolled_at desc nulls last, ae.source, ae.enrollment_id desc
            ), last_payment as (
                select a.student_id, max(p.paid_on) as paid_on
                from payment p
                join student_current_account a on a.id = p.student_current_account_id
                where p.status = 'APPROVED'
                group by a.student_id
            ), base as (
                select s.id as student_id, per.name as person_name, per.last_name, per.file as person_file, per.dni,
                       coalesce(oc.career_name, lac.career_name) as career_name,
                       coalesce(cnt.installments, 0) as overdue_installments,
                       md.total_debt, md.currency as debt_currency, lp.paid_on as last_payment_date,
                       case when s.id in (:blockedIds) then 2 when coalesce(cnt.installments, 0) > 0 then 1 else 0 end as standing_rank
                from student s
                join person per on per.id = s.person_id
                left join overdue_count cnt on cnt.student_id = s.id
                left join main_debt md on md.student_id = s.id
                left join oldest_overdue_career oc on oc.student_id = s.id
                left join latest_active_career lac on lac.student_id = s.id
                left join last_payment lp on lp.student_id = s.id
                where s.withdrawn_at is null
                  and (exists (select 1 from course_enrollment x where x.student_id = s.id and x.status in (""" + ACTIVE_COURSE_STATUSES + """
                  ))
                    or exists (select 1 from program_enrollment x where x.student_id = s.id and x.status in (""" + ACTIVE_PROGRAM_STATUSES + """
                  ))
                    or exists (select 1 from invoice i join student_current_account a on a.id = i.student_current_account_id where a.student_id = s.id))
            )
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final StudentDebtBlockFinder debtBlockFinder;

    public AccountStatementReader(NamedParameterJdbcTemplate jdbc, StudentDebtBlockFinder debtBlockFinder) {
        this.jdbc = jdbc;
        this.debtBlockFinder = debtBlockFinder;
    }

    public AccountStatementPageResponse readPage(AccountStatementPageQuery command) {
        int page = Math.max(command.page(), 0);
        int size = Math.min(Math.max(command.size(), 1), PageResponse.MAX_SIZE);
        MapSqlParameterSource parameters = baseParameters();
        String searchCondition = searchCondition(command.search(), parameters);
        String careerCondition = careerCondition(command.career(), parameters);

        AccountStatementCountsResponse counts = readCounts(searchCondition + careerCondition, parameters);
        List<String> careers = readCareers(searchCondition, parameters);
        long total = totalOf(command.status(), counts);

        parameters.addValue("limit", size).addValue("offset", (long) page * size);
        String sql = BASE + "select * from base b where true" + searchCondition + careerCondition + statusCondition(command.status())
                + " order by " + orderBy(command.sortBy(), command.sortDirection()) + " limit :limit offset :offset";
        List<AccountStatementItemResponse> items = jdbc.query(sql, parameters, (row, index) -> {
            int overdueInstallments = row.getInt("overdue_installments");
            Money debt = overdueInstallments == 0 || row.getBigDecimal("total_debt") == null ? null
                    : Money.of(row.getBigDecimal("total_debt"), Currency.valueOf(row.getString("debt_currency")));
            Date lastPayment = row.getDate("last_payment_date");
            return new AccountStatementItemResponse(row.getLong("student_id"), row.getString("last_name") + ", " + row.getString("person_name"),
                    row.getString("person_file"), row.getString("dni"), row.getString("career_name"), overdueInstallments, debt,
                    lastPayment == null ? null : lastPayment.toLocalDate(), standingOf(row.getInt("standing_rank")));
        });
        return new AccountStatementPageResponse(items, page, size, total, counts, careers);
    }

    public AccountStatementCountsResponse readCounts() {
        MapSqlParameterSource parameters = baseParameters();
        return readCounts("", parameters);
    }

    private MapSqlParameterSource baseParameters() {
        List<Long> candidates = jdbc.queryForList(CANDIDATES_QUERY, new MapSqlParameterSource(), Long.class);
        Set<Long> blocked = debtBlockFinder.findBlockedStudentIds(candidates);
        List<Long> blockedIds = blocked.isEmpty() ? List.of(NO_STUDENT) : new ArrayList<>(blocked);
        return new MapSqlParameterSource().addValue("blockedIds", blockedIds);
    }

    private AccountStatementCountsResponse readCounts(String conditions, MapSqlParameterSource parameters) {
        return jdbc.queryForObject(BASE + """
                select count(*) as total,
                       count(*) filter (where standing_rank = 2) as blocked,
                       count(*) filter (where overdue_installments > 0) as overdue,
                       count(*) filter (where overdue_installments = 0) as up_to_date
                from base b where true""" + conditions, parameters, (row, index) -> new AccountStatementCountsResponse(row.getLong("total"),
                row.getLong("blocked"), row.getLong("overdue"), row.getLong("up_to_date")));
    }

    private List<String> readCareers(String searchCondition, MapSqlParameterSource parameters) {
        return jdbc.queryForList(BASE + "select distinct b.career_name from base b where b.career_name is not null" + searchCondition
                + " order by b.career_name", parameters, String.class);
    }

    private static long totalOf(AccountStatementStanding status, AccountStatementCountsResponse counts) {
        if (status == null) {
            return counts.all();
        }
        return switch (status) {
            case BLOCKED -> counts.blocked();
            case OVERDUE -> counts.overdue();
            case UP_TO_DATE -> counts.upToDate();
        };
    }

    private static String statusCondition(AccountStatementStanding status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case BLOCKED -> " and b.standing_rank = 2";
            case OVERDUE -> " and b.overdue_installments > 0";
            case UP_TO_DATE -> " and b.overdue_installments = 0";
        };
    }

    private static String careerCondition(String career, MapSqlParameterSource parameters) {
        if (career == null || career.isBlank()) {
            return "";
        }
        parameters.addValue("career", career);
        return " and b.career_name = :career";
    }

    private static String searchCondition(String search, MapSqlParameterSource parameters) {
        if (search == null || search.isBlank()) {
            return "";
        }
        StringBuilder condition = new StringBuilder();
        String[] terms = search.trim().split("\\s+");
        for (int index = 0; index < terms.length; index++) {
            String name = "term" + index;
            parameters.addValue(name, LikePatterns.contains(terms[index].toLowerCase(Locale.ROOT)));
            condition.append(" and (unaccent(lower(b.person_name)) like unaccent(:").append(name).append(") escape '\\'")
                    .append(" or unaccent(lower(b.last_name)) like unaccent(:").append(name).append(") escape '\\'")
                    .append(" or lower(b.dni) like :").append(name).append(" escape '\\'")
                    .append(" or lower(b.person_file) like :").append(name).append(" escape '\\')");
        }
        return condition.toString();
    }

    private static String orderBy(AccountStatementSortField field, AccountStatementSortDirection direction) {
        String dir = direction == AccountStatementSortDirection.ASC ? " asc" : " desc";
        String tieBreak = ", b.student_id";
        return switch (field) {
            case STUDENT -> "lower(b.last_name)" + dir + ", lower(b.person_name)" + dir + tieBreak;
            case CAREER -> "b.career_name" + dir + " nulls last" + tieBreak;
            case OVERDUE_INSTALLMENTS -> "b.overdue_installments" + dir + tieBreak;
            case DEBT -> "coalesce(b.total_debt, 0)" + dir + tieBreak;
            case LAST_PAYMENT -> "b.last_payment_date" + dir + " nulls last" + tieBreak;
            case STANDING -> "b.standing_rank" + dir + ", coalesce(b.total_debt, 0) desc, lower(b.last_name), lower(b.person_name)" + tieBreak;
        };
    }

    private static AccountStatementStanding standingOf(int rank) {
        return switch (rank) {
            case 2 -> AccountStatementStanding.BLOCKED;
            case 1 -> AccountStatementStanding.OVERDUE;
            default -> AccountStatementStanding.UP_TO_DATE;
        };
    }
}
