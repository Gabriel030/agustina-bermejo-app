package com.red_escuela.backend.evaluation.domain;

public record CommissionClosureColumnFilter(String commission, String instructor, Integer minStudents, Integer maxStudents) {

    public static final CommissionClosureColumnFilter NONE = new CommissionClosureColumnFilter(null, null, null, null);
}
