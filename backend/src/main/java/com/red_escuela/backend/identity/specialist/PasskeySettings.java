package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.exception.PasskeyNotAvailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class PasskeySettings {
    private static final Pattern DOMAIN_NAME = Pattern.compile("[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*");
    private static final Pattern IPV4_ADDRESS = Pattern.compile("[0-9]+(\\.[0-9]+){3}");
    private static final Pattern LOCALHOST_ORIGIN = Pattern.compile("http://localhost(:[0-9]{1,5})?");
    private static final Pattern HTTPS_ORIGIN = Pattern.compile("https://([^/:?#\\s]+)(:[0-9]{1,5})?");
    private static final int MAX_RP_ID_LENGTH = 253;

    private final boolean enabled;
    private final String rpId;
    private final String rpName;
    private final Set<String> allowedOrigins;
    private final int maxPerPerson;
    private final int challengeSeconds;
    private final boolean satisfiesMfa;
    private final int maxDaysWithoutPassword;

    public PasskeySettings(@Value("${app.passkey.enabled:false}") boolean enabled,
                           @Value("${app.passkey.rp-id:}") String rpId,
                           @Value("${app.passkey.rp-name:Red Escuela}") String rpName,
                           @Value("${app.passkey.allowed-origins:}") String allowedOrigins,
                           @Value("${app.passkey.max-per-person:10}") int maxPerPerson,
                           @Value("${app.passkey.challenge-seconds:120}") int challengeSeconds,
                           @Value("${app.passkey.satisfies-mfa:true}") boolean satisfiesMfa,
                           @Value("${app.passkey.max-days-without-password:30}") int maxDaysWithoutPassword,
                           Environment environment) {
        this.enabled = enabled;
        this.rpId = rpId == null ? "" : rpId;
        this.rpName = rpName;
        this.allowedOrigins = parseOrigins(allowedOrigins);
        this.maxPerPerson = maxPerPerson;
        this.challengeSeconds = challengeSeconds;
        this.satisfiesMfa = satisfiesMfa;
        this.maxDaysWithoutPassword = maxDaysWithoutPassword;
        if (enabled) {
            validate(environment.acceptsProfiles(Profiles.of("local")));
        }
    }

    public boolean enabled() {
        return enabled;
    }

    public void requireEnabled() {
        if (!enabled) {
            throw new PasskeyNotAvailableException();
        }
    }

    public String rpId() {
        return rpId;
    }

    public String rpName() {
        return rpName;
    }

    public Set<String> allowedOrigins() {
        return allowedOrigins;
    }

    public int maxPerPerson() {
        return maxPerPerson;
    }

    public int challengeSeconds() {
        return challengeSeconds;
    }

    public boolean satisfiesMfa() {
        return satisfiesMfa;
    }

    public int maxDaysWithoutPassword() {
        return maxDaysWithoutPassword;
    }

    private void validate(boolean localProfile) {
        requireValidRpId();
        if (rpName == null || rpName.isBlank()) {
            throw invalid("app.passkey.rp-name no puede estar vacío");
        }
        if (maxPerPerson < 1) {
            throw invalid("app.passkey.max-per-person debe ser al menos 1");
        }
        if (challengeSeconds < 1) {
            throw invalid("app.passkey.challenge-seconds debe ser al menos 1");
        }
        if (maxDaysWithoutPassword < 0) {
            throw invalid("app.passkey.max-days-without-password no puede ser negativo");
        }
        if (allowedOrigins.isEmpty()) {
            throw invalid("app.passkey.allowed-origins debe tener al menos un origen");
        }
        allowedOrigins.forEach(origin -> requireValidOrigin(origin, localProfile));
    }

    private void requireValidRpId() {
        if (rpId.isBlank()) {
            throw invalid("app.passkey.rp-id no puede estar vacío");
        }
        if (IPV4_ADDRESS.matcher(rpId).matches() || rpId.contains(":")) {
            throw invalid("app.passkey.rp-id no puede ser una dirección IP: " + rpId);
        }
        if (rpId.length() > MAX_RP_ID_LENGTH || !DOMAIN_NAME.matcher(rpId).matches()) {
            throw invalid("app.passkey.rp-id debe ser un dominio en minúsculas, sin esquema, puerto ni barras: " + rpId);
        }
    }

    private void requireValidOrigin(String origin, boolean localProfile) {
        if (LOCALHOST_ORIGIN.matcher(origin).matches()) {
            if (!localProfile) {
                throw invalid("app.passkey.allowed-origins admite http://localhost solo en el perfil local: " + origin);
            }
            if (!"localhost".equals(rpId)) {
                throw invalid("el origen " + origin + " exige app.passkey.rp-id=localhost");
            }
            return;
        }
        var matcher = HTTPS_ORIGIN.matcher(origin);
        if (!matcher.matches()) {
            throw invalid("app.passkey.allowed-origins debe tener orígenes https://dominio sin barra final: " + origin);
        }
        String host = matcher.group(1);
        if (!host.equals(rpId) && !host.endsWith("." + rpId)) {
            throw invalid("el origen " + origin + " no pertenece al dominio app.passkey.rp-id=" + rpId);
        }
    }

    private static Set<String> parseOrigins(String raw) {
        if (raw == null) {
            return Set.of();
        }
        Set<String> origins = new LinkedHashSet<>();
        Arrays.stream(raw.split(",")).map(String::trim).filter(origin -> !origin.isEmpty()).forEach(origins::add);
        return Set.copyOf(origins);
    }

    private static IllegalStateException invalid(String message) {
        return new IllegalStateException(message);
    }
}
