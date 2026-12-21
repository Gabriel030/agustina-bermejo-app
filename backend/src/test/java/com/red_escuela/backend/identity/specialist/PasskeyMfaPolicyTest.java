package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PasskeyMfaPolicyTest {

    private final MfaPolicy mfaPolicy = mock(MfaPolicy.class);
    private final PasskeySettings settings = mock(PasskeySettings.class);
    private final PasskeyMfaPolicy policy = new PasskeyMfaPolicy(mfaPolicy, settings);
    private final Person person = new Person();

    @Test
    void personWithoutMfaIsNeverAsked() {
        when(settings.satisfiesMfa()).thenReturn(false);

        assertThat(policy.requiresCodeAfterPasskey(person, handle(true))).isFalse();
    }

    @Test
    void personWithMfaIsNotAskedByDefault() {
        when(mfaPolicy.requiresMfa(person)).thenReturn(true);
        when(settings.satisfiesMfa()).thenReturn(true);

        assertThat(policy.requiresCodeAfterPasskey(person, handle(false))).isFalse();
    }

    @Test
    void personWithMfaWhoOptedInIsAsked() {
        when(mfaPolicy.requiresMfa(person)).thenReturn(true);
        when(settings.satisfiesMfa()).thenReturn(true);

        assertThat(policy.requiresCodeAfterPasskey(person, handle(true))).isTrue();
    }

    @Test
    void personWithMfaIsAskedWhenSettingsDoNotLetPasskeySatisfyMfa() {
        when(mfaPolicy.requiresMfa(person)).thenReturn(true);
        when(settings.satisfiesMfa()).thenReturn(false);

        assertThat(policy.requiresCodeAfterPasskey(person, handle(false))).isTrue();
    }

    @Test
    void roleThatRequiresMfaIsAlwaysAsked() {
        when(mfaPolicy.roleRequires(person)).thenReturn(true);
        when(settings.satisfiesMfa()).thenReturn(true);

        assertThat(policy.requiresCodeAfterPasskey(person, handle(false))).isTrue();
    }

    private static PersonPasskeyHandle handle(boolean requireMfaCode) {
        return PersonPasskeyHandle.builder().personId(1L).requireMfaCode(requireMfaCode).build();
    }
}
