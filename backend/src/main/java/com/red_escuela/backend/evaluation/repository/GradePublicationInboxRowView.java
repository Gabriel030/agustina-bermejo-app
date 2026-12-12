package com.red_escuela.backend.evaluation.repository;

import java.time.LocalDateTime;

public interface GradePublicationInboxRowView {

    String getSectionKind();

    Long getSectionId();

    String getSubjectName();

    String getSectionName();

    String getCode();

    Long getTermId();

    String getTermLabel();

    String getGradeType();

    Integer getSequenceNumber();

    Long getGradeCount();

    Long getSubmittedById();

    String getSubmittedByName();

    LocalDateTime getSubmittedAt();
}
