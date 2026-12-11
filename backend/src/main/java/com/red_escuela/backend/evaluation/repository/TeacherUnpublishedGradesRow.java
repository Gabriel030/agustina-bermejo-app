package com.red_escuela.backend.evaluation.repository;

public interface TeacherUnpublishedGradesRow {

    Long getSectionId();

    String getGradeType();

    Integer getSequenceNumber();

    Long getTotal();
}
