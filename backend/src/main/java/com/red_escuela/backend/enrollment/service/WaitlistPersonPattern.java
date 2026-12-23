package com.red_escuela.backend.enrollment.service;

import java.util.Locale;

final class WaitlistPersonPattern {

    private WaitlistPersonPattern() {
    }

    static String of(String text) {
        return "%" + text.trim().toLowerCase(Locale.ROOT) + "%";
    }
}
