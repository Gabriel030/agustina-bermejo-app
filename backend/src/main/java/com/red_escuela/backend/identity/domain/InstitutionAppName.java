package com.red_escuela.backend.identity.domain;

public record InstitutionAppName(String name, String shortName) {

    public static final String DEFAULT_NAME = "Agustina Bermejo";

    private static final int MAX_SHORT_NAME_LENGTH = 12;

    public static InstitutionAppName of(String rawName) {
        String name = rawName == null || rawName.isBlank() ? DEFAULT_NAME : rawName.trim();
        return new InstitutionAppName(name, shortNameOf(name));
    }

    private static String shortNameOf(String name) {
        if (name.length() <= MAX_SHORT_NAME_LENGTH) {
            return name;
        }
        String[] words = name.split("\\s+");
        if (words.length == 1) {
            return name.substring(0, MAX_SHORT_NAME_LENGTH);
        }
        return words[0] + " " + words[1].charAt(0) + ".";
    }
}
