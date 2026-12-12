package com.red_escuela.backend.evaluation.repository;

import java.time.LocalDateTime;

public interface GradePublicationHistoryRowView {

    String getAction();

    Long getActorPersonId();

    String getActorName();

    LocalDateTime getOccurredAt();

    String getReason();
}
