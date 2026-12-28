package com.red_escuela.backend.platform.domain;

public record HostCapacity(Long memTotalBytes, Long diskTotalBytes) {

    public static HostCapacity unknown() {
        return new HostCapacity(null, null);
    }
}
