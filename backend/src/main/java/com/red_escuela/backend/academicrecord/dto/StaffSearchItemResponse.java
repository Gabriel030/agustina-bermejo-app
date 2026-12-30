package com.red_escuela.backend.academicrecord.dto;

import java.util.List;
public record StaffSearchItemResponse(Long id, String firstName, String lastName, List<String> roles) {
}
