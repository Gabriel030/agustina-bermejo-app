package com.red_escuela.backend.billing.recipient.dto;

import com.red_escuela.backend.billing.recipient.domain.BillingRecipientChange;
import java.time.LocalDateTime;
import org.springframework.lang.Nullable;

public record BillingRecipientChangeResponse(Long id, LocalDateTime changedAt, Long changedByPersonId, @Nullable String changedByName,
        @Nullable String reason, BillingRecipientResponse previous, BillingRecipientResponse current) {

    public static BillingRecipientChangeResponse from(BillingRecipientChange change, @Nullable String changedByName) {
        return new BillingRecipientChangeResponse(change.getId(), change.getChangedAt(), change.getChangedByPersonId(), changedByName,
                change.getReason(), BillingRecipientResponse.from(change.getPreviousValues()),
                BillingRecipientResponse.from(change.getNewValues()));
    }
}
