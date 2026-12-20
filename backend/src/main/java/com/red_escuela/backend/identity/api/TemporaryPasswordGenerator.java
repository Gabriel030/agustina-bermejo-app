package com.red_escuela.backend.identity.api;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
class TemporaryPasswordGenerator {
    private static final String UPPERCASE = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWERCASE = "abcdefghijkmnpqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String ALL = UPPERCASE + LOWERCASE + DIGITS;
    private static final int LENGTH = 14;

    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        List<Character> characters = new ArrayList<>(LENGTH);
        characters.add(pick(UPPERCASE));
        characters.add(pick(LOWERCASE));
        characters.add(pick(DIGITS));
        while (characters.size() < LENGTH) {
            characters.add(pick(ALL));
        }
        Collections.shuffle(characters, secureRandom);
        StringBuilder password = new StringBuilder(LENGTH);
        characters.forEach(password::append);
        return password.toString();
    }

    private char pick(String alphabet) {
        return alphabet.charAt(secureRandom.nextInt(alphabet.length()));
    }
}
