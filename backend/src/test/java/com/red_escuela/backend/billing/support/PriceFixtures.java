package com.red_escuela.backend.billing.support;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.time.MutableClock;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;
import java.util.List;

public final class PriceFixtures {

    private PriceFixtures() {
    }

    public static Long persistPriceVersion(Long programId, Long courseId, FeeType feeType, String description, Money amount, LocalDate effectiveFrom, Long createdById) {
        return persistPriceVersion(programId, courseId, feeType, description, amount, effectiveFrom, createdById, null, null);
    }

    public static Long persistPriceVersion(Long programId, Long courseId, FeeType feeType, String description, Money amount, LocalDate effectiveFrom, Long createdById,
                                           String marketingDiscountType, java.math.BigDecimal marketingDiscountValue) {
        JdbcTemplate jdbc = BillingTestApplicationContext.bean(JdbcTemplate.class);
        Long priceId = findOrInsertPrice(jdbc, programId, courseId, feeType, description, amount);
        String status = effectiveFrom.isAfter(LocalDate.now(MutableClock.INSTANCE)) ? "SCHEDULED" : "EFFECTIVE";
        boolean percentage = "PERCENTAGE".equals(marketingDiscountType);
        boolean fixed = "FIXED".equals(marketingDiscountType);
        return jdbc.queryForObject("insert into price_version (price_id, amount, amount_currency, effective_from, status, change_reason, proposed_by_id, proposed_at, "
                + "decided_by_id, decided_at, direct_publication, marketing_discount_type, marketing_discount_percentage, marketing_discount_amount, marketing_discount_amount_currency) "
                + "values (?, ?, ?, ?, ?, 'Fixture', ?, now(), ?, now(), true, ?, ?, ?, ?) returning id",
                Long.class, priceId, amount.amount(), amount.currency().name(), effectiveFrom, status, createdById, createdById, marketingDiscountType,
                percentage ? marketingDiscountValue.movePointLeft(2) : null, fixed ? marketingDiscountValue : null, fixed ? amount.currency().name() : null);
    }

    public static void persistEditionPriceVersion(Long courseId, Long editionId, Money amount, LocalDate effectiveFrom, Long createdById) {
        JdbcTemplate jdbc = BillingTestApplicationContext.bean(JdbcTemplate.class);
        List<Long> found = jdbc.queryForList("select id from price where fee_type = 'MONTHLY_INSTALLMENT' and academic_offering_cycle_id = ?", Long.class, editionId);
        Long priceId = found.isEmpty()
                ? jdbc.queryForObject("insert into price (course_id, academic_offering_cycle_id, fee_type, currency, description) values (?, ?, 'MONTHLY_INSTALLMENT', ?, 'Cuota de comisión') returning id",
                        Long.class, courseId, editionId, amount.currency().name())
                : found.get(0);
        String status = effectiveFrom.isAfter(LocalDate.now(MutableClock.INSTANCE)) ? "SCHEDULED" : "EFFECTIVE";
        jdbc.update("insert into price_version (price_id, amount, amount_currency, effective_from, status, change_reason, proposed_by_id, proposed_at, "
                        + "decided_by_id, decided_at, direct_publication) values (?, ?, ?, ?, ?, 'Fixture', ?, now(), ?, now(), true)",
                priceId, amount.amount(), amount.currency().name(), effectiveFrom, status, createdById, createdById);
    }

    public static void persistProgramCatalogPrices(Long programId) {
        persistHistoricalPrice(programId, null, FeeType.MONTHLY_INSTALLMENT);
        persistHistoricalPrice(programId, null, FeeType.ENROLLMENT_FEE);
    }

    public static void persistCourseCatalogPrice(Long courseId) {
        persistHistoricalPrice(null, courseId, FeeType.MONTHLY_INSTALLMENT);
    }

    private static void persistHistoricalPrice(Long programId, Long courseId, FeeType feeType) {
        JdbcTemplate jdbc = BillingTestApplicationContext.bean(JdbcTemplate.class);
        Money amount = Money.of(java.math.BigDecimal.valueOf(1000), Currency.ARS);
        Long priceId = findOrInsertPrice(jdbc, programId, courseId, feeType, "Precio de catálogo", amount);
        jdbc.update("insert into price_version (price_id, amount, amount_currency, effective_from, status, change_reason, proposed_by_id, proposed_at, "
                + "decided_by_id, decided_at, direct_publication) select ?, ?, ?, ?, 'SUPERSEDED', 'Fixture', id, now(), id, now(), true from person order by id limit 1",
                priceId, amount.amount(), amount.currency().name(), LocalDate.of(2000, 1, 1));
    }

    private static Long findOrInsertPrice(JdbcTemplate jdbc, Long programId, Long courseId, FeeType feeType, String description, Money amount) {
        List<Long> found = jdbc.queryForList("select id from price where fee_type = ? and program_id is not distinct from ? and course_id is not distinct from ? and academic_offering_cycle_id is null",
                Long.class, feeType.name(), programId, courseId);
        if (!found.isEmpty()) {
            return found.get(0);
        }
        return jdbc.queryForObject("insert into price (program_id, course_id, fee_type, currency, description) values (?, ?, ?, ?, ?) returning id",
                Long.class, programId, courseId, feeType.name(), amount.currency().name(), description);
    }
}
