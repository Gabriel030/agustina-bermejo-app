package com.red_escuela.backend.website.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

public record ServiceApiKeyToken(String keyId, String secret) {

    private static final String PREFIX = "abw";
    private static final String SEPARATOR = "_";
    private static final int KEY_ID_BYTES = 8;
    private static final int SECRET_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    public static ServiceApiKeyToken generate() {
        return new ServiceApiKeyToken(HexFormat.of().formatHex(randomBytes(KEY_ID_BYTES)),
                Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes(SECRET_BYTES)));
    }

    public static Optional<ServiceApiKeyToken> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String[] parts = value.split(SEPARATOR, 3);
        if (parts.length != 3 || !PREFIX.equals(parts[0]) || parts[1].isEmpty() || parts[2].isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new ServiceApiKeyToken(parts[1], parts[2]));
    }

    public String value() {
        return String.join(SEPARATOR, PREFIX, keyId, secret);
    }

    public String secretHash() {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }

    public boolean matches(String expectedHash) {
        return MessageDigest.isEqual(secretHash().getBytes(StandardCharsets.UTF_8),
                expectedHash.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public String toString() {
        return "ServiceApiKeyToken[keyId=" + keyId + "]";
    }

    private static byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        RANDOM.nextBytes(bytes);
        return bytes;
    }
}
