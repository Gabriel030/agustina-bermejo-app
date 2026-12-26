package com.red_escuela.backend.enrollment.api;

public record StudentRosterQuery(Long planId, Long cohortId, Integer entryYear, String search, StudentRosterSort sort) {

    public StudentRosterQuery {
        sort = sort == null ? StudentRosterSort.NAME : sort;
    }
}
