package com.red_escuela.backend.evaluation.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;

public interface TeacherSectionLinkRow {

    String getSectionKind();

    Long getSectionId();

    String getSubjectName();

    String getSectionName();

    String getCode();

    String getCareerName();

    String getTermLabel();

    LocalDateTime getTermStart();

    LocalDateTime getTermEnd();

    String getRole();

    LocalDateTime getLinkEnd();

    Long getStudentCount();

    Long getRepeatingCount();

    String getConfigStatus();

    LocalDateTime getConfigSubmittedAt();

    LocalDateTime getConfigReviewedAt();

    LocalDate getTp1Date();

    LocalDate getTp2Date();

    LocalDate getTp3Date();

    LocalDate getExam1Date();

    LocalDate getExam2Date();

    LocalDate getExam3Date();

    LocalDate getExam4Date();

    LocalDate getFinal1Date();

    LocalDate getFinal2Date();

    String getClosureStatus();

    Long getSnapshotCount();

    Long getApprovedCount();

    Long getToFinalCount();

    Long getFreeCount();
}
