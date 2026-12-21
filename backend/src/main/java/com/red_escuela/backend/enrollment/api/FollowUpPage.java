package com.red_escuela.backend.enrollment.api;

import java.util.List;

public record FollowUpPage<T>(List<T> items, long total) {

    public FollowUpPage {
        items = List.copyOf(items);
    }
}
