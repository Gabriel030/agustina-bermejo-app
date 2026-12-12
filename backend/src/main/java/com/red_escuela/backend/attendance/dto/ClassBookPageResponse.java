package com.red_escuela.backend.attendance.dto;

import java.util.List;

public record ClassBookPageResponse(List<ClassBookEntryResponse> items, long totalElements, int page, int size) {
}
