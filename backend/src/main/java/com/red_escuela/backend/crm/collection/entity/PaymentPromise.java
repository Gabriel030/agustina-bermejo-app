package com.red_escuela.backend.crm.collection.entity;

import com.red_escuela.backend.shared.domain.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "payment_promise")
@Getter
@NoArgsConstructor
public class PaymentPromise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "collection_case_id", nullable = false)
    private Long collectionCaseId;

    @Column(name = "contact_note_id", nullable = false)
    private Long contactNoteId;

    @Column(name = "promised_date", nullable = false)
    private LocalDate promisedDate;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "promised_amount", precision = 14, scale = 2)),
            @AttributeOverride(name = "currency", column = @Column(name = "currency", length = 3))})
    private Money promisedAmount;

    @Column(name = "registered_by_person_id", nullable = false)
    private Long registeredByPersonId;

    @Column(name = "registered_at", nullable = false)
    private LocalDateTime registeredAt;

    @Column(name = "settled_at")
    private LocalDateTime settledAt;

    @Column(name = "broken_task_id")
    private Long brokenTaskId;

    public static PaymentPromise register(Long collectionCaseId, Long contactNoteId, LocalDate promisedDate, Money promised,
                                          Long registeredByPersonId, LocalDateTime now) {
        PaymentPromise promise = new PaymentPromise();
        promise.collectionCaseId = collectionCaseId;
        promise.contactNoteId = contactNoteId;
        promise.promisedDate = promisedDate;
        promise.promisedAmount = promised;
        promise.registeredByPersonId = registeredByPersonId;
        promise.registeredAt = now;
        return promise;
    }

    public Money promisedMoney() {
        return promisedAmount;
    }

    public boolean isBrokenFlagged() {
        return brokenTaskId != null;
    }

    public void settleAsFulfilled(LocalDateTime now) {
        this.settledAt = now;
    }

    public void settleAsBroken(Long taskId, LocalDateTime now) {
        this.brokenTaskId = taskId;
        this.settledAt = now;
    }

    public String auditSnapshot() {
        return "promisedDate=" + promisedDate + ",promisedAmount="
                + (promisedAmount == null ? "none" : promisedAmount.amount().toPlainString() + " " + promisedAmount.currency());
    }
}
