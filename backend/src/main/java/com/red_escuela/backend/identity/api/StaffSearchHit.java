package com.red_escuela.backend.identity.api;

import java.util.List;
public record StaffSearchHit(Long id, String firstName, String lastName, List<String> roles) {
}
