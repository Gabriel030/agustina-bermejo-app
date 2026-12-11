package com.red_escuela.backend.shared.export;

public record ExportedFile(String filename, String contentType, byte[] content) {
}
