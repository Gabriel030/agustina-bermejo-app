package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.exception.InvalidRouteQueryException;

import java.time.LocalDateTime;

public record InstanceRoutesQuery(Long instituteId, LocalDateTime from, LocalDateTime to, RouteSort sort, int limit) {

    public static final int MAX_LIMIT = 100;

    public InstanceRoutesQuery {
        if (!from.isBefore(to)) {
            throw InvalidRouteQueryException.of("'from' tiene que ser anterior a 'to'");
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw InvalidRouteQueryException.of("el límite tiene que estar entre 1 y " + MAX_LIMIT);
        }
    }

    public static InstanceRoutesQuery of(Long instituteId, LocalDateTime from, LocalDateTime to, String sortName, int limit) {
        return new InstanceRoutesQuery(instituteId, from, to, RouteSort.parse(sortName), limit);
    }
}
