package com.red_escuela.backend.identity.entity;

import com.red_escuela.backend.identity.domain.AccountStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PersonAccountStatusTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 1, 12, 0);

    private Person personWithTemporaryPassword(LocalDateTime expiresAt) {
        Person person = new Person();
        person.setPassword("hash");
        person.setMustChangePassword(true);
        person.setTemporaryPasswordExpiresAt(expiresAt);
        return person;
    }

    @Test
    void aPersonWhoChoseTheirPasswordIsActive() {
        Person person = new Person();
        person.setPassword("hash");

        assertThat(person.accountStatus(NOW)).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void aGoogleAccountWithoutPasswordIsActive() {
        Person person = new Person();
        person.setGoogleSubjectId("subject");

        assertThat(person.accountStatus(NOW)).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void anUnexpiredTemporaryPasswordIsAPendingInvitation() {
        assertThat(personWithTemporaryPassword(NOW.plusHours(1)).accountStatus(NOW))
                .isEqualTo(AccountStatus.INVITATION_PENDING);
    }

    @Test
    void anExpiredTemporaryPasswordMeansThePersonNeverSignedIn() {
        assertThat(personWithTemporaryPassword(NOW.minusHours(1)).accountStatus(NOW))
                .isEqualTo(AccountStatus.NEVER_SIGNED_IN);
    }

    @Test
    void aPersonWithoutCredentialsNeverSignedIn() {
        assertThat(new Person().accountStatus(NOW)).isEqualTo(AccountStatus.NEVER_SIGNED_IN);
    }
}
