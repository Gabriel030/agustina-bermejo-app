package com.red_escuela.backend.announcement.dto;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public record RecipientPageQuery(String search, int page, int size, boolean unpaged) {

    public static final int DEFAULT_SIZE = 200;
    public static final int MAX_SIZE = 500;

    public RecipientPageQuery {
        search = search == null || search.isBlank() ? null : search.trim();
        page = Math.max(page, 0);
        size = Math.min(Math.max(size, 1), MAX_SIZE);
    }

    public static RecipientPageQuery of(String search, Integer page, Integer size) {
        boolean unpaged = page == null && size == null;
        return new RecipientPageQuery(search, page == null ? 0 : page, size == null ? DEFAULT_SIZE : size, unpaged);
    }

    public String likePattern() {
        if (search == null) {
            return "%";
        }
        String escaped = search.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    public Pageable toPageable() {
        return unpaged ? Pageable.unpaged() : PageRequest.of(page, size);
    }
}
