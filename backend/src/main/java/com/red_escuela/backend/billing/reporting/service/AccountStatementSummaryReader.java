package com.red_escuela.backend.billing.reporting.service;

import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementCountsResponse;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementSummaryResponse;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.Clock;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class AccountStatementSummaryReader {

    private final NamedParameterJdbcTemplate jdbc;
    private final InvoiceRepository invoiceRepository;
    private final AccountStatementReader accountStatementReader;
    private final Clock clock;

    public AccountStatementSummaryReader(NamedParameterJdbcTemplate jdbc, InvoiceRepository invoiceRepository,
                                         AccountStatementReader accountStatementReader, Clock clock) {
        this.jdbc = jdbc;
        this.invoiceRepository = invoiceRepository;
        this.accountStatementReader = accountStatementReader;
        this.clock = clock;
    }

    public AccountStatementSummaryResponse readSummary() {
        YearMonth month = YearMonth.now(clock);
        MapSqlParameterSource period = new MapSqlParameterSource().addValue("from", Date.valueOf(month.atDay(1)))
                .addValue("to", Date.valueOf(month.plusMonths(1).atDay(1)));
        AccountStatementCountsResponse counts = accountStatementReader.readCounts();
        Long issuedInvoices = jdbc.queryForObject("select count(*) from invoice i where i.document_status = 'ISSUED' "
                + "and i.issue_date >= :from and i.issue_date < :to", period, Long.class);
        return new AccountStatementSummaryResponse(month.toString(), readCollected(period), readOverdueDebt(), (int) counts.overdue(),
                (int) counts.blocked(), issuedInvoices.intValue());
    }

    private List<AccountStatementSummaryResponse.CollectedAmount> readCollected(MapSqlParameterSource period) {
        Map<Currency, AccountStatementSummaryResponse.CollectedAmount> byCurrency = new EnumMap<>(Currency.class);
        jdbc.query("""
                select p.currency, coalesce(sum(p.approved_amount - p.refunded_amount), 0) as total, count(*) as payments
                from payment p
                where p.status = 'APPROVED' and p.paid_on >= :from and p.paid_on < :to
                group by p.currency
                """, period, row -> {
            Currency currency = Currency.valueOf(row.getString("currency"));
            byCurrency.put(currency, new AccountStatementSummaryResponse.CollectedAmount(Money.of(row.getBigDecimal("total"), currency), row.getInt("payments")));
        });
        List<AccountStatementSummaryResponse.CollectedAmount> result = new ArrayList<>();
        for (Currency currency : Currency.values()) {
            if (currency == Currency.ARS || byCurrency.containsKey(currency)) {
                result.add(byCurrency.getOrDefault(currency, new AccountStatementSummaryResponse.CollectedAmount(Money.zero(currency), 0)));
            }
        }
        return result;
    }

    private List<Money> readOverdueDebt() {
        Map<Currency, Money> byCurrency = new EnumMap<>(Currency.class);
        for (InvoiceRepository.CurrencyTotal row : invoiceRepository.sumOutstandingAmountByPaymentStatus(InvoicePaymentStatus.OVERDUE.name())) {
            Currency currency = Currency.valueOf(row.getCurrency());
            byCurrency.put(currency, Money.of(row.getTotal(), currency));
        }
        List<Money> result = new ArrayList<>();
        for (Currency currency : Currency.values()) {
            if (currency == Currency.ARS || byCurrency.containsKey(currency)) {
                result.add(byCurrency.getOrDefault(currency, Money.zero(currency)));
            }
        }
        return result;
    }
}
