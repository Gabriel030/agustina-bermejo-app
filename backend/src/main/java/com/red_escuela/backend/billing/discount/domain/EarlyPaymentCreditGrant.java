package com.red_escuela.backend.billing.discount.domain;

import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Immutable
@Table(name = "early_payment_credit_grant")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EarlyPaymentCreditGrant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "invoice_id", nullable = false, updatable = false)
    private Long invoiceId;

    @Column(name = "invoice_line_id", nullable = false, updatable = false)
    private Long invoiceLineId;

    @Column(name = "credit_note_id", nullable = false, updatable = false)
    private Long creditNoteId;

    @Column(name = "discount_definition_id", nullable = false, updatable = false)
    private Long discountDefinitionId;

    @Column(name = "payment_allocation_id", nullable = false, updatable = false)
    private Long paymentAllocationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false, updatable = false, length = 3)
    private Currency currency;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "value.amount", column = @Column(name = "early_payment_saving", nullable = false, updatable = false)),
            @AttributeOverride(name = "value.currency", column = @Column(name = "currency", nullable = false, insertable = false, updatable = false))})
    private NonNegativeMoney earlyPaymentSaving;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "value.amount", column = @Column(name = "applied_discount", nullable = false, updatable = false)),
            @AttributeOverride(name = "value.currency", column = @Column(name = "currency", nullable = false, insertable = false, updatable = false))})
    private NonNegativeMoney appliedDiscount;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "value.amount", column = @Column(name = "credit_amount", nullable = false, updatable = false)),
            @AttributeOverride(name = "value.currency", column = @Column(name = "currency", nullable = false, insertable = false, updatable = false))})
    private NonNegativeMoney creditAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static EarlyPaymentCreditGrant record(Long invoiceId, Long invoiceLineId, Long creditNoteId, Long discountDefinitionId, Long paymentAllocationId,
                                                 NonNegativeMoney earlyPaymentSaving, NonNegativeMoney appliedDiscount, NonNegativeMoney creditAmount,
                                                 LocalDateTime createdAt) {
        Objects.requireNonNull(creditAmount, "creditAmount");
        EarlyPaymentCreditGrant grant = new EarlyPaymentCreditGrant();
        grant.invoiceId = Objects.requireNonNull(invoiceId, "invoiceId");
        grant.invoiceLineId = Objects.requireNonNull(invoiceLineId, "invoiceLineId");
        grant.creditNoteId = Objects.requireNonNull(creditNoteId, "creditNoteId");
        grant.discountDefinitionId = Objects.requireNonNull(discountDefinitionId, "discountDefinitionId");
        grant.paymentAllocationId = Objects.requireNonNull(paymentAllocationId, "paymentAllocationId");
        grant.currency = creditAmount.value().currency();
        grant.earlyPaymentSaving = Objects.requireNonNull(earlyPaymentSaving, "earlyPaymentSaving");
        grant.appliedDiscount = Objects.requireNonNull(appliedDiscount, "appliedDiscount");
        grant.creditAmount = creditAmount;
        grant.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        return grant;
    }
}
