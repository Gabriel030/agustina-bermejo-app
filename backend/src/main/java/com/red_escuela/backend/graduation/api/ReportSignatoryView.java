package com.red_escuela.backend.graduation.api;

public record ReportSignatoryView(Long id, String name, String role, byte[] signaturePng) {
}
