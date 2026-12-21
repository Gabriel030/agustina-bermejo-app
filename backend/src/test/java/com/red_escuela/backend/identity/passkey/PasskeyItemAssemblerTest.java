package com.red_escuela.backend.identity.passkey;

import com.red_escuela.backend.identity.dto.PasskeyDeviceKind;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import com.red_escuela.backend.identity.specialist.PasskeyItemAssembler;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class PasskeyItemAssemblerTest {

    private final PasskeyItemAssembler assembler = new PasskeyItemAssembler();

    private PasskeyDeviceKind kindOf(String transports, String userAgentSummary) {
        return assembler.assemble(PersonPasskey.builder().id(1L).deviceName("Equipo").transports(transports)
                .userAgentSummary(userAgentSummary).createdAt(LocalDateTime.now()).build()).deviceKind();
    }

    @Test
    void hybridTransportIsAPhone() {
        assertThat(kindOf("hybrid,internal", "Chrome · Windows")).isEqualTo(PasskeyDeviceKind.PHONE);
    }

    @Test
    void internalAuthenticatorOnAMobileSystemIsAPhone() {
        assertThat(kindOf("internal", "Safari · iOS")).isEqualTo(PasskeyDeviceKind.PHONE);
    }

    @Test
    void internalAuthenticatorOnADesktopSystemIsAComputer() {
        assertThat(kindOf("internal", "Chrome · Windows")).isEqualTo(PasskeyDeviceKind.COMPUTER);
    }

    @Test
    void securityKeyPluggedIntoAPhoneIsStillOther() {
        assertThat(kindOf("usb,nfc", "Chrome · Android")).isEqualTo(PasskeyDeviceKind.OTHER);
    }

    @Test
    void unknownDeviceIsOther() {
        assertThat(kindOf(null, null)).isEqualTo(PasskeyDeviceKind.OTHER);
    }

    @Test
    void knownDesktopWithoutTransportsIsAComputer() {
        assertThat(kindOf(null, "Firefox · Linux")).isEqualTo(PasskeyDeviceKind.COMPUTER);
    }
}
