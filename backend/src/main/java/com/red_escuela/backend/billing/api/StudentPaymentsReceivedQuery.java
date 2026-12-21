package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Component
@Transactional(readOnly = true)
public class StudentPaymentsReceivedQuery {

    private static final String NET_APPROVED_BETWEEN = """
            select coalesce(sum(coalesce(p.approved_amount, p.amount) - p.refunded_amount), 0)
            from payment p
            join student_current_account a on a.id = p.student_current_account_id
            join (select payment_id, min(occurred_at) as approved_at
                  from payment_status_change
                  where to_status = 'APPROVED'
                  group by payment_id) c on c.payment_id = p.id
            where a.student_id = :studentId
              and p.currency = :currency
              and p.status in ('APPROVED', 'REFUNDED')
              and c.approved_at >= :from
              and c.approved_at < :until""";

    private final NamedParameterJdbcTemplate jdbc;

    public StudentPaymentsReceivedQuery(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Money approvedBetween(Long studentId, LocalDate fromInclusive, LocalDate toInclusive, Currency currency) {
        BigDecimal total = jdbc.queryForObject(NET_APPROVED_BETWEEN, new MapSqlParameterSource()
                .addValue("studentId", studentId)
                .addValue("currency", currency.name())
                .addValue("from", fromInclusive.atStartOfDay())
                .addValue("until", toInclusive.plusDays(1).atStartOfDay()), BigDecimal.class);
        return Money.of(total == null ? BigDecimal.ZERO : total, currency);
    }
}
