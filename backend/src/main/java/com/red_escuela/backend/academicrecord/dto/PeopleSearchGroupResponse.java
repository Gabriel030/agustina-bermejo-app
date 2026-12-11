package com.red_escuela.backend.academicrecord.dto;

import java.util.List;

public record PeopleSearchGroupResponse<T>(List<T> items, long total) {

    public static <T> PeopleSearchGroupResponse<T> empty() {
        return new PeopleSearchGroupResponse<>(List.of(), 0);
    }
}
