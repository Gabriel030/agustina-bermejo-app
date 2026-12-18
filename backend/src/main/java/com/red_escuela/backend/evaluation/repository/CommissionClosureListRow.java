package com.red_escuela.backend.evaluation.repository;

import java.time.LocalDateTime;

public interface CommissionClosureListRow {

    String getSectionKind();

    Long getSectionId();

    Long getClosureId();

    String getSubjectName();

    String getSectionName();

    String getCode();

    Long getTermId();

    String getTermLabel();

    String getInstructorNames();

    Long getStudentCount();

    Long getGradedCount();

    Long getPromoteCount();

    Long getToReviewCount();

    Long getSnapshotCount();

    String getStatus();

    LocalDateTime getStatusDate();

    String getReportNumber();

    Integer getReportVersion();

    String getBook();

    String getFolio();
}
