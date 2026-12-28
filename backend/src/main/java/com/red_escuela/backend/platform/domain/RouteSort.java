package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.exception.InvalidRouteQueryException;

import java.util.Arrays;
import java.util.Comparator;

public enum RouteSort {
    P95("p95", Comparator.comparing(RouteTrafficRow::p95Ms, Comparator.nullsFirst(Comparator.naturalOrder())).reversed()),
    ERRORS("errors", Comparator.comparingLong(RouteTrafficRow::errors).reversed()),
    COUNT("count", Comparator.comparingLong(RouteTrafficRow::count).reversed());

    private final String publicName;
    private final Comparator<RouteTrafficRow> comparator;

    RouteSort(String publicName, Comparator<RouteTrafficRow> comparator) {
        this.publicName = publicName;
        this.comparator = comparator;
    }

    public static RouteSort parse(String name) {
        return Arrays.stream(values())
                .filter(sort -> sort.publicName.equals(name))
                .findFirst()
                .orElseThrow(() -> InvalidRouteQueryException.of("el orden '" + name + "' no existe"));
    }

    Comparator<RouteTrafficRow> comparator() {
        return comparator;
    }
}
