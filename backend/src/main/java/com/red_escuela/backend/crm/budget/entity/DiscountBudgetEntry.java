package com.red_escuela.backend.crm.budget.entity;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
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
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "discount_budget_entry")
@Getter
@NoArgsConstructor
public class DiscountBudgetEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "budget_id", nullable = false)
    private Long budgetId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private DiscountBudgetEntryType type;

    @Column(name = "is_exception", nullable = false)
    private boolean exception;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 14, scale = 2)),
            @AttributeOverride(name = "currency", column = @Column(name = "currency", nullable = false, length = 3))})
    private Money amount;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "created_by_person_id", nullable = false)
    private Long createdByPersonId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public static DiscountBudgetEntry record(Long budgetId, DiscountBudgetEntryType type, boolean exception, Money amount,
                                             String reason, Long createdByPersonId, LocalDateTime now) {
        DiscountBudgetEntry entry = new DiscountBudgetEntry();
        entry.budgetId = budgetId;
        entry.type = type;
        entry.exception = exception;
        entry.amount = amount;
        entry.reason = reason;
        entry.createdByPersonId = createdByPersonId;
        entry.createdAt = now;
        return entry;
    }

    public String auditSnapshot() {
        return "budget=" + budgetId + ", type=" + type + ", exception=" + exception + ", amount="
                + amount.amount().toPlainString() + " " + amount.currency();
    }
}
