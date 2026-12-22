package com.red_escuela.backend.platform.domain;

import java.util.Set;
import java.util.regex.Pattern;

public record RequestCounter(String method, String route, int statusClass) {

    private static final Set<String> METHODS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE", "HEAD", "OPTIONS");
    private static final Pattern ROUTE = Pattern.compile("^[A-Za-z0-9/{}._()-]*$");
    private static final int ROUTE_MAX_LENGTH = 200;

    public boolean isReportableRoute() {
        return METHODS.contains(method) && route.length() <= ROUTE_MAX_LENGTH && ROUTE.matcher(route).matches();
    }
}
