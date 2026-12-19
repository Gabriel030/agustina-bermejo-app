package com.red_escuela.backend.identity.specialist;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class RecoveryCodeGenerator {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int GROUP_LENGTH = 5;
    private static final int CODE_COUNT = 10;

    private final SecureRandom secureRandom = new SecureRandom();

    public List<String> generate() {
        List<String> codes = new ArrayList<>(CODE_COUNT);
        for (int i = 0; i < CODE_COUNT; i++) {
            codes.add(randomGroup() + "-" + randomGroup());
        }
        return codes;
    }

    public String normalize(String input) {
        return input == null ? "" : input.trim().toUpperCase(Locale.ROOT).replace(" ", "");
    }

    public boolean looksLikeRecoveryCode(String normalized) {
        return normalized.matches("[A-Z2-9]{" + GROUP_LENGTH + "}-?[A-Z2-9]{" + GROUP_LENGTH + "}");
    }

    public String canonical(String normalized) {
        String compact = normalized.replace("-", "");
        return compact.substring(0, GROUP_LENGTH) + "-" + compact.substring(GROUP_LENGTH);
    }

    private String randomGroup() {
        StringBuilder group = new StringBuilder(GROUP_LENGTH);
        for (int i = 0; i < GROUP_LENGTH; i++) {
            group.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        return group.toString();
    }
}
