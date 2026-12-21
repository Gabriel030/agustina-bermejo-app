package com.red_escuela.backend.shared.mail;

import java.util.Locale;

public enum SmtpEncryption {
    STARTTLS,
    SSL,
    NONE;

    public static SmtpEncryption parse(String value) {
        if (value == null || value.isBlank()) {
            return STARTTLS;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "starttls", "tls" -> STARTTLS;
            case "ssl", "smtps" -> SSL;
            case "none" -> NONE;
            default -> throw new IllegalArgumentException("app.mail.smtp.encryption must be starttls, ssl or none but was " + value);
        };
    }
}
