package com.red_escuela.backend.billing.recipient.domain;

import com.red_escuela.backend.billing.recipient.exception.InvalidCuitException;
import java.util.Set;
import java.util.regex.Pattern;

public record Cuit(String value) {

    private static final Pattern PLAIN = Pattern.compile("\\d{11}");
    private static final Pattern WITH_HYPHENS = Pattern.compile("\\d{2}-\\d{8}-\\d");
    private static final int[] WEIGHTS = {5, 4, 3, 2, 7, 6, 5, 4, 3, 2};
    private static final Set<String> VALID_PREFIXES = Set.of("20", "23", "24", "25", "26", "27", "30", "33", "34");
    private static final int NO_VERIFIER_DIGIT = -1;

    public Cuit {
        if (value == null || !PLAIN.matcher(value).matches() || !VALID_PREFIXES.contains(value.substring(0, 2))
                || verifierDigitOf(value) != Character.digit(value.charAt(10), 10)) {
            throw new InvalidCuitException();
        }
    }

    public static Cuit parse(String raw) {
        if (raw == null) {
            throw new InvalidCuitException();
        }
        if (WITH_HYPHENS.matcher(raw).matches()) {
            return new Cuit(raw.replace("-", ""));
        }
        return new Cuit(raw);
    }

    public String formatted() {
        return value.substring(0, 2) + "-" + value.substring(2, 10) + "-" + value.substring(10);
    }

    private static int verifierDigitOf(String digits) {
        int sum = 0;
        for (int position = 0; position < WEIGHTS.length; position++) {
            sum += Character.digit(digits.charAt(position), 10) * WEIGHTS[position];
        }
        int remainder = sum % 11;
        if (remainder == 0) {
            return 0;
        }
        if (remainder == 1) {
            return NO_VERIFIER_DIGIT;
        }
        return 11 - remainder;
    }
}
