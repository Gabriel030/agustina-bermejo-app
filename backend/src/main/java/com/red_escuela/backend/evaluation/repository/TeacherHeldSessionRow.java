package com.red_escuela.backend.evaluation.repository;

import java.time.LocalDate;

public interface TeacherHeldSessionRow {

    Long getSectionId();

    LocalDate getClassDate();
}
