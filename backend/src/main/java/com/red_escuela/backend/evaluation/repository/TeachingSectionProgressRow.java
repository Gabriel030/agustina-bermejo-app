package com.red_escuela.backend.evaluation.repository;

import java.time.LocalDateTime;

public interface TeachingSectionProgressRow {

    String getSectionKind();

    Long getSectionId();

    LocalDateTime getTermStart();

    LocalDateTime getTermEnd();

    String getClosureStatus();

    Long getStudentCount();

    Long getSnapshotCount();

    Long getApprovedCount();

    Long getToFinalCount();

    Long getFreeCount();
}
