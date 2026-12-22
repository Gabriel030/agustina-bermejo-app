package com.red_escuela.backend.platform.domain;

import java.util.regex.Pattern;

public record ErrorCounter(int status, String code) {

    private static final Pattern CODE = Pattern.compile("^[A-Za-z0-9_.-]*$");
    private static final int CODE_MAX_LENGTH = 80;

    public boolean isReportable() {
        return status >= 100 && status <= 599 && code.length() <= CODE_MAX_LENGTH && CODE.matcher(code).matches();
    }
}
