package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.PlanOpenTransferBatchPort;
import com.red_escuela.backend.academicstructure.api.PlanStudentStandingsPort;
import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.exception.PlanCorrectionInvalidException;
import com.red_escuela.backend.academicstructure.exception.PlanCorrectionStalePreviewException;
import com.red_escuela.backend.academicstructure.exception.PlanHasOpenTransferBatchException;
import com.red_escuela.backend.academicstructure.repository.PlanStructureCorrectionRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

class PlanCorrectionConfirmerTest {

    private static final Long PLAN_ID = 5L;
    private static final String CURRENT_FINGERPRINT = "current";

    private PlanStructureFingerprinter fingerprinter;
    private PlanOpenTransferBatchPort openTransferBatchPort;
    private PlanCorrectionConfirmer confirmer;

    @BeforeEach
    void setUp() {
        fingerprinter = Mockito.mock(PlanStructureFingerprinter.class);
        openTransferBatchPort = Mockito.mock(PlanOpenTransferBatchPort.class);
        when(fingerprinter.of(PLAN_ID)).thenReturn(CURRENT_FINGERPRINT);
        confirmer = new PlanCorrectionConfirmer(Mockito.mock(PlanStudentStandingsPort.class), openTransferBatchPort,
                Mockito.mock(PlanCorrectionApplier.class), fingerprinter,
                Mockito.mock(PlanStructureCorrectionRepository.class), Mockito.mock(CurrentActorFinder.class),
                new ObjectMapper(), Mockito.mock(EntityManager.class), Mockito.mock(PlanCorrectionAnnouncer.class),
                Clock.fixed(Instant.parse("2026-12-24T12:00:00Z"), ZoneOffset.UTC));
    }

    private static PlanCorrectionRequest request(String reason, String fingerprint) {
        return new PlanCorrectionRequest(PlanCorrectionType.REMOVE_PREREQUISITE, 10L, 11L, null, null, null, null,
                null, null, null, reason, fingerprint);
    }

    @Test
    void givenReasonShorterThanTenCharacters_whenConfirming_thenItIsRejectedAsInvalid() {
        assertThatThrownBy(() -> confirmer.confirm(PLAN_ID, request("corto", CURRENT_FINGERPRINT)))
                .isInstanceOf(PlanCorrectionInvalidException.class)
                .hasMessageContaining("10");
    }

    @Test
    void givenBlankReason_whenConfirming_thenItIsRejectedAsInvalid() {
        assertThatThrownBy(() -> confirmer.confirm(PLAN_ID, request("          ", CURRENT_FINGERPRINT)))
                .isInstanceOf(PlanCorrectionInvalidException.class);
    }

    @Test
    void givenFingerprintOfAnOlderPreview_whenConfirming_thenItIsRejectedAsStale() {
        assertThatThrownBy(() -> confirmer.confirm(PLAN_ID, request("motivo suficiente", "old")))
                .isInstanceOf(PlanCorrectionStalePreviewException.class);
    }

    @Test
    void givenMissingFingerprint_whenConfirming_thenItIsRejectedAsStale() {
        assertThatThrownBy(() -> confirmer.confirm(PLAN_ID, request("motivo suficiente", null)))
                .isInstanceOf(PlanCorrectionStalePreviewException.class);
    }

    @Test
    void givenTransferBatchInSignature_whenConfirming_thenItIsRejected() {
        when(openTransferBatchPort.hasOpenTransferBatch(PLAN_ID)).thenReturn(true);

        assertThatThrownBy(() -> confirmer.confirm(PLAN_ID, request("motivo suficiente", CURRENT_FINGERPRINT)))
                .isInstanceOf(PlanHasOpenTransferBatchException.class);
    }
}
