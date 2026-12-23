package com.red_escuela.backend.notification.invitation;

import com.red_escuela.backend.notification.invitation.domain.InvitationTemporaryPasswordValidity;
import com.red_escuela.backend.shared.exception.RequestFieldOutOfRangeException;
import com.red_escuela.backend.shared.exception.RequestFieldRequiredException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InvitationTemporaryPasswordValidityTest {

    @Test
    void acceptsOneAndThirtyDaysAsTheInclusiveBounds() {
        assertThat(InvitationTemporaryPasswordValidity.ofDays(1).days()).isEqualTo(1);
        assertThat(InvitationTemporaryPasswordValidity.ofDays(30).asDuration()).isEqualTo(Duration.ofDays(30));
    }

    @Test
    void rejectsZeroNegativeAndMoreThanThirtyDays() {
        assertThatThrownBy(() -> InvitationTemporaryPasswordValidity.ofDays(0)).isInstanceOf(RequestFieldOutOfRangeException.class);
        assertThatThrownBy(() -> InvitationTemporaryPasswordValidity.ofDays(-3)).isInstanceOf(RequestFieldOutOfRangeException.class);
        assertThatThrownBy(() -> InvitationTemporaryPasswordValidity.ofDays(31)).isInstanceOf(RequestFieldOutOfRangeException.class);
    }

    @Test
    void rejectsAMissingValue() {
        assertThatThrownBy(() -> InvitationTemporaryPasswordValidity.ofDays(null)).isInstanceOf(RequestFieldRequiredException.class);
    }
}
