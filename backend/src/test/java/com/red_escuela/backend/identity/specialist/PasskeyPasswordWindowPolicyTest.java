package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PasskeyPasswordWindowPolicyTest {

    private static final LocalDateTime LAST_PASSWORD_LOGIN = LocalDateTime.of(2026, 12, 1, 10, 0);

    private final PasskeySettings settings = mock(PasskeySettings.class);
    private final PasskeyPasswordWindowPolicy policy = new PasskeyPasswordWindowPolicy(settings);
    private final PersonPasskeyHandle handle = PersonPasskeyHandle.builder().personId(1L).lastPasswordLoginAt(LAST_PASSWORD_LOGIN).build();

    @BeforeEach
    void useFixedClock() {
        when(settings.maxDaysWithoutPassword()).thenReturn(30);
        com.red_escuela.backend.shared.time.ApplicationTime.useClock(MutableClock.INSTANCE);
    }

    @AfterEach
    void resetClock() {
        MutableClock.INSTANCE.reset();
    }

    @Test
    void passwordIsRequiredOnlyAfterTheLimitHasPassed() {
        Person person = personWithPassword();

        MutableClock.INSTANCE.setDateTime(LAST_PASSWORD_LOGIN.plusDays(30));
        assertThat(policy.isPasswordRequired(person, handle)).isFalse();

        MutableClock.INSTANCE.setDateTime(LAST_PASSWORD_LOGIN.plusDays(30).plusSeconds(1));
        assertThat(policy.isPasswordRequired(person, handle)).isTrue();
    }

    @Test
    void zeroDaysMeansNoExpiry() {
        when(settings.maxDaysWithoutPassword()).thenReturn(0);
        MutableClock.INSTANCE.setDateTime(LAST_PASSWORD_LOGIN.plusDays(5000));

        assertThat(policy.isPasswordRequired(personWithPassword(), handle)).isFalse();
        assertThat(policy.passwordRequiredAt(personWithPassword(), handle)).isEmpty();
    }

    @Test
    void personWithoutPasswordNeverExpires() {
        MutableClock.INSTANCE.setDateTime(LAST_PASSWORD_LOGIN.plusDays(5000));

        assertThat(policy.isPasswordRequired(new Person(), handle)).isFalse();
    }

    @Test
    void passwordRequiredAtIsLastPasswordLoginPlusConfiguredDays() {
        assertThat(policy.passwordRequiredAt(personWithPassword(), handle)).contains(LAST_PASSWORD_LOGIN.plusDays(30));
    }

    private static Person personWithPassword() {
        Person person = new Person();
        person.setPassword("hash");
        return person;
    }
}
