package com.red_escuela.backend.billing.debtblock.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class DebtBlockStudentLookup {

    private final NamedParameterJdbcTemplate jdbc;

    public DebtBlockStudentLookup(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean exists(Long studentId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select exists (select 1 from student where id = :id)", new MapSqlParameterSource("id", studentId), Boolean.class));
    }
}
