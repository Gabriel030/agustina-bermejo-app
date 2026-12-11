package com.red_escuela.backend.billing.invoice.dto;


import java.util.List;
import java.util.Objects;

public record ReceiptUploader(Long personId, String name, String role, boolean internal) {

    private static final List<String> ROLE_PRIORITY = List.of("DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR", "DOCENTE", "ALUMNO");

    public static ReceiptUploader of(Long uploaderPersonId, String uploaderName, Long payerPersonId, List<String> roleNames) {
        if (uploaderPersonId == null) {
            return null;
        }
        boolean internal = !Objects.equals(uploaderPersonId, payerPersonId);
        String role = ROLE_PRIORITY.stream().filter(roleNames::contains).findFirst().orElse(null);
        return new ReceiptUploader(uploaderPersonId, uploaderName, role, internal);
    }
}
