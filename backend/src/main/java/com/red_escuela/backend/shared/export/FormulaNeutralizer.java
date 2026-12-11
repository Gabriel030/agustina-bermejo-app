package com.red_escuela.backend.shared.export;

public final class FormulaNeutralizer {

    private static final String FORMULA_TRIGGERS = "=+-@\t\r";

    private FormulaNeutralizer() {
    }

    public static String neutralize(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return FORMULA_TRIGGERS.indexOf(value.charAt(0)) >= 0 ? "'" + value : value;
    }
}
