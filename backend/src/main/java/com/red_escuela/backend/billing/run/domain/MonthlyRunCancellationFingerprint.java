package com.red_escuela.backend.billing.run.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Collectors;

public final class MonthlyRunCancellationFingerprint {

    private MonthlyRunCancellationFingerprint() {
    }

    public static String of(List<MonthlyRunCancellationLine> lines) {
        String canonical = lines.stream().sorted(Comparator.comparing(MonthlyRunCancellationLine::invoiceId)).map(MonthlyRunCancellationLine::stateKey)
                .collect(Collectors.joining("|"));
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("The cancellation fingerprint could not be computed", exception);
        }
    }
}
