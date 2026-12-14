package com.red_escuela.backend.crm.budget.entity;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetCategory;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetPeriod;
import com.red_escuela.backend.shared.domain.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "discount_budget")
@Getter
@NoArgsConstructor
public class DiscountBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private DiscountBudgetCategory category;

    @Column(name = "period_year", nullable = false)
    private int periodYear;

    @Column(name = "period_quarter", nullable = false)
    private int periodQuarter;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "limit_amount", nullable = false, precision = 14, scale = 2)),
            @AttributeOverride(name = "currency", column = @Column(name = "currency", nullable = false, length = 3))})
    private Money limit;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "created_by_person_id", nullable = false)
    private Long createdByPersonId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static DiscountBudget open(DiscountBudgetCategory category, DiscountBudgetPeriod period, Money limit,
                                      Long createdByPersonId, LocalDateTime now) {
        DiscountBudget budget = new DiscountBudget();
        budget.category = category;
        budget.periodYear = period.year();
        budget.periodQuarter = period.quarter();
        budget.periodStart = period.start();
        budget.periodEnd = period.end();
        budget.limit = limit;
        budget.createdByPersonId = createdByPersonId;
        budget.createdAt = now;
        budget.updatedAt = now;
        return budget;
    }

    public void changeLimit(Money newLimit, LocalDateTime now) {
        this.limit = newLimit;
        this.updatedAt = now;
    }

    public boolean hasVersion(long expected) {
        return version == expected;
    }

    public String auditSnapshot() {
        return "category=" + category + ", period=" + periodYear + "T" + periodQuarter + ", limit="
                + limit.amount().toPlainString() + " " + limit.currency();
    }
}
