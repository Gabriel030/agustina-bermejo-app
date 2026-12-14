package com.red_escuela.backend.crm.budget.domain;

public enum SortDirection {
    ASC("asc"),
    DESC("desc");

    private final String sql;

    SortDirection(String sql) {
        this.sql = sql;
    }

    public String sql() {
        return sql;
    }

    public static SortDirection parse(String raw) {
        for (SortDirection direction : values()) {
            if (direction.sql.equalsIgnoreCase(raw)) {
                return direction;
            }
        }
        return null;
    }
}
