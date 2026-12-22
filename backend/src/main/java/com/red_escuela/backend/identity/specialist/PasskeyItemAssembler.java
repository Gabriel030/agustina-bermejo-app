package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.PasskeyDeviceKind;
import com.red_escuela.backend.identity.dto.PasskeyItemResponse;
import com.red_escuela.backend.identity.entity.PersonPasskey;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class PasskeyItemAssembler {
    private static final List<String> MOBILE_SYSTEMS = List.of("Android", "iOS");
    private static final List<String> EXTERNAL_TRANSPORTS = List.of("usb", "nfc", "ble");

    public PasskeyItemResponse assemble(PersonPasskey passkey) {
        return new PasskeyItemResponse(passkey.getId(), passkey.getDeviceName(), classify(passkey), passkey.getCreatedAt(),
                passkey.getLastUsedAt(), passkey.isSuspect());
    }

    private PasskeyDeviceKind classify(PersonPasskey passkey) {
        List<String> transports = passkey.getTransports() == null ? List.of() : Arrays.asList(passkey.getTransports().split(","));
        boolean mobile = runsOnMobileSystem(passkey.getUserAgentSummary());
        boolean platformAuthenticator = transports.contains("internal") || transports.contains("hybrid");
        if (!platformAuthenticator && transports.stream().anyMatch(EXTERNAL_TRANSPORTS::contains)) {
            return PasskeyDeviceKind.OTHER;
        }
        if (transports.contains("hybrid") || mobile) {
            return PasskeyDeviceKind.PHONE;
        }
        if (platformAuthenticator || userAgentIsKnown(passkey.getUserAgentSummary())) {
            return PasskeyDeviceKind.COMPUTER;
        }
        return PasskeyDeviceKind.OTHER;
    }

    private boolean runsOnMobileSystem(String userAgentSummary) {
        return userAgentSummary != null && MOBILE_SYSTEMS.stream().anyMatch(userAgentSummary::endsWith);
    }

    private boolean userAgentIsKnown(String userAgentSummary) {
        return userAgentSummary != null && !userAgentSummary.isBlank();
    }
}
