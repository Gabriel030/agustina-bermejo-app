package com.red_escuela.backend.shared.export;

public record ExportSigner(String name, String role, byte[] signaturePng) {
}
