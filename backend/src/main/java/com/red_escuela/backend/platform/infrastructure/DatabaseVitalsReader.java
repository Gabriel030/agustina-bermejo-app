package com.red_escuela.backend.platform.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class DatabaseVitalsReader {

    private final JdbcTemplate jdbc;

    public DatabaseVitalsReader(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Long> readSizeBytes() {
        return Optional.ofNullable(jdbc.queryForObject("select pg_database_size(current_database())", Long.class));
    }

    public Optional<Integer> readConnections() {
        return Optional.ofNullable(jdbc.queryForObject(
                "select count(*)::int from pg_stat_activity where datname = current_database()", Integer.class));
    }

    public Optional<Integer> readMaxConnections() {
        return Optional.ofNullable(jdbc.queryForObject("select setting::int from pg_settings where name = 'max_connections'", Integer.class));
    }

    public Optional<Long> readLongestActiveQueryMillis() {
        return Optional.ofNullable(jdbc.queryForObject(
                "select coalesce(max(extract(epoch from (clock_timestamp() - query_start)) * 1000), 0)::bigint "
                        + "from pg_stat_activity where datname = current_database() and state = 'active' and pid <> pg_backend_pid()",
                Long.class));
    }

    public Optional<Integer> readLastMigrationVersion() {
        return Optional.ofNullable(jdbc.queryForObject(
                "select max(version::int) from flyway_schema_history where success and version ~ '^[0-9]+$'", Integer.class));
    }
}
