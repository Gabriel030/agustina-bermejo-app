package com.red_escuela.backend.announcement.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ReorderNewsItemsRequest(@NotEmpty @Size(max = 200) List<@NotNull Long> ids) {
}
