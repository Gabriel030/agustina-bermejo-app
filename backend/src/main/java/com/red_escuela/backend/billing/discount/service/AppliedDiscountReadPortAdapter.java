package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentStatus;
import com.red_escuela.backend.billing.invoice.domain.InvoiceDocumentType;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.AppliedDiscountQuery;
import com.red_escuela.backend.shared.module.AppliedDiscountReadPort;
import com.red_escuela.backend.shared.module.AppliedDiscountSummary;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Transactional(readOnly = true)
public class AppliedDiscountReadPortAdapter implements AppliedDiscountReadPort {

    private static final List<String> CAMPAIGN_TYPES = List.of(DiscountType.COHORT_PROMOTION.name(), DiscountType.COHORT_ENTRY.name(),
            DiscountType.PROMOTION.name());

    private static final String SUMMARY = """
            select coalesce(sum(l.amount), 0) as gross,
                   coalesce(sum(case when d.discount_type = :scholarship then d.discount_amount else 0 end), 0) as scholarships,
                   coalesce(sum(case when d.discount_type in (:campaigns) then d.discount_amount else 0 end), 0) as campaigns,
                   coalesce(sum(case when d.discount_type = :individual then d.discount_amount else 0 end), 0) as individual_offers,
                   coalesce(sum(case when d.discount_type = :annualUpfront then d.discount_amount else 0 end), 0) as automatic
              from invoice_line l
              join invoice i on i.id = l.invoice_id
              left join invoice_discount d on d.invoice_line_id = l.id and d.consumption_released_at is null
             where l.fee_type = :feeType
               and l.charge_key_released_at is null
               and l.period between :periodStart and :periodEnd
               and i.currency = :currency
               and i.document_type = :documentType
               and i.document_status in (:liveStatuses)
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public AppliedDiscountReadPortAdapter(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public AppliedDiscountSummary summarizeAppliedDiscounts(AppliedDiscountQuery query) {
        Currency currency = query.currency();
        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("scholarship", DiscountType.SCHOLARSHIP.name())
                .addValue("campaigns", CAMPAIGN_TYPES)
                .addValue("individual", DiscountType.INDIVIDUAL.name())
                .addValue("annualUpfront", DiscountType.ANNUAL_UPFRONT.name())
                .addValue("feeType", FeeType.MONTHLY_INSTALLMENT.name())
                .addValue("periodStart", query.periodStart())
                .addValue("periodEnd", query.periodEnd())
                .addValue("currency", currency.name())
                .addValue("documentType", InvoiceDocumentType.INVOICE.name())
                .addValue("liveStatuses", List.of(InvoiceDocumentStatus.AWAITING_PAYMENT.name(), InvoiceDocumentStatus.ISSUED.name()));
        return jdbc.queryForObject(SUMMARY, parameters, (rs, index) -> new AppliedDiscountSummary(
                Money.of(rs.getBigDecimal("gross"), currency),
                Money.of(rs.getBigDecimal("scholarships"), currency),
                Money.of(rs.getBigDecimal("campaigns"), currency),
                Money.of(rs.getBigDecimal("individual_offers"), currency),
                Money.of(rs.getBigDecimal("automatic"), currency)));
    }
}
