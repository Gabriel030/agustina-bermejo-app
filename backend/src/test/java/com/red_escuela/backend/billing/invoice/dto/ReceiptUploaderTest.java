package com.red_escuela.backend.billing.invoice.dto;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReceiptUploaderTest {

    @Test
    void subdirectorUploaderIsReportedWithItsOwnRole() {
        assertThat(ReceiptUploader.of(3L, "Ana Paz", null, List.of("SUBDIRECTOR")).role()).isEqualTo("SUBDIRECTOR");
    }

    @Test
    void directorOutranksSubdirectorAndSubdirectorOutranksAdministrative() {
        assertThat(ReceiptUploader.of(3L, "Ana Paz", null, List.of("SUBDIRECTOR", "DIRECTOR")).role()).isEqualTo("DIRECTOR");
        assertThat(ReceiptUploader.of(3L, "Ana Paz", null, List.of("ADMINISTRATIVO", "SUBDIRECTOR")).role()).isEqualTo("SUBDIRECTOR");
    }

    @Test
    void uploaderIsInternalOnlyWhenItIsNotThePayer() {
        assertThat(ReceiptUploader.of(1000L, "Ana Paz", Long.valueOf(1000L), List.of()).internal()).isFalse();
        assertThat(ReceiptUploader.of(1000L, "Ana Paz", 1001L, List.of()).internal()).isTrue();
        assertThat(ReceiptUploader.of(1000L, "Ana Paz", null, List.of()).internal()).isTrue();
    }

    @Test
    void receiptWithoutUploaderHasNoUploader() {
        assertThat(ReceiptUploader.of(null, null, 1000L, List.of())).isNull();
    }
}
