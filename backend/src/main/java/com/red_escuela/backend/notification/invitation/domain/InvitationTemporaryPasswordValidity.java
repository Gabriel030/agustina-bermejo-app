package com.red_escuela.backend.notification.invitation.domain;

import com.red_escuela.backend.shared.exception.RequestFieldOutOfRangeException;
import com.red_escuela.backend.shared.exception.RequestFieldRequiredException;

import java.time.Duration;

public record InvitationTemporaryPasswordValidity(int days) {

    public static final int MIN_DAYS = 1;
    public static final int MAX_DAYS = 30;

    public InvitationTemporaryPasswordValidity {
        if (days < MIN_DAYS || days > MAX_DAYS) {
            throw new RequestFieldOutOfRangeException("temporaryPasswordValidityDays must be between " + MIN_DAYS + " and " + MAX_DAYS);
        }
    }

    public static InvitationTemporaryPasswordValidity ofDays(Integer days) {
        if (days == null) {
            throw new RequestFieldRequiredException("temporaryPasswordValidityDays is required");
        }
        return new InvitationTemporaryPasswordValidity(days);
    }

    public Duration asDuration() {
        return Duration.ofDays(days);
    }
}
