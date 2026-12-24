package com.red_escuela.backend.billing.recipient.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Entity
@Table(name = "billing_recipient_profile_change")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BillingRecipientChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "profile_id", nullable = false, updatable = false)
    private Long profileId;

    @Column(name = "changed_by_person_id", nullable = false, updatable = false)
    private Long changedByPersonId;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    @Column(name = "reason", length = 500, updatable = false)
    private String reason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "previous_values", nullable = false, columnDefinition = "jsonb", updatable = false)
    private BillingRecipientValues previousValues;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_values", nullable = false, columnDefinition = "jsonb", updatable = false)
    private BillingRecipientValues newValues;

    public static BillingRecipientChange record(Long profileId, Long changedByPersonId, LocalDateTime changedAt, String reason,
            BillingRecipientValues previousValues, BillingRecipientValues newValues) {
        BillingRecipientChange change = new BillingRecipientChange();
        change.profileId = profileId;
        change.changedByPersonId = changedByPersonId;
        change.changedAt = changedAt;
        change.reason = reason;
        change.previousValues = previousValues;
        change.newValues = newValues;
        return change;
    }
}
