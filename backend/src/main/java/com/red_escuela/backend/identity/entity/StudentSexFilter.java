package com.red_escuela.backend.identity.entity;

import java.util.Set;

public enum StudentSexFilter {
    MALE(Set.of("M", "MALE")),
    FEMALE(Set.of("F", "FEMALE")),
    NO_DATA(Set.of());

    private final Set<String> storedCodes;

    StudentSexFilter(Set<String> storedCodes) {
        this.storedCodes = storedCodes;
    }

    public Set<String> storedCodes() {
        return storedCodes;
    }

    public static Set<String> knownStoredCodes() {
        return Set.of("M", "MALE", "F", "FEMALE");
    }
}
