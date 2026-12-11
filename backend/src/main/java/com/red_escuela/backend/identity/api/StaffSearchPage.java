package com.red_escuela.backend.identity.api;

import java.util.List;

public record StaffSearchPage(List<StaffSearchHit> items, long total) {
}
