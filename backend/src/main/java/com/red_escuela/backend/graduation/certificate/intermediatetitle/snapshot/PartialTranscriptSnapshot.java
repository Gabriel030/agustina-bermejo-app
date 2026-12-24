package com.red_escuela.backend.graduation.certificate.intermediatetitle.snapshot;

import com.red_escuela.backend.graduation.certificate.engine.SignatorySnapshot;

import java.time.LocalDate;
import java.util.List;

public record PartialTranscriptSnapshot(
        String holderFullName,
        String documentTypeLabel,
        String documentNumber,
        String programName,
        String institutionName,
        Long intermediateTitleId,
        String titleName,
        String resolution,
        List<PartialTranscriptLine> subjects,
        LocalDate issuedOn,
        List<SignatorySnapshot> signatories,
        String templateRef) {

    public PartialTranscriptSnapshot {
        subjects = subjects == null ? List.of() : List.copyOf(subjects);
        signatories = signatories == null ? List.of() : List.copyOf(signatories);
    }
}
