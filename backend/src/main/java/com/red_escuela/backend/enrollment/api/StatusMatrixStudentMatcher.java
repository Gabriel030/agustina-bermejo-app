package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository.StatusMatrixStudentRow;

import java.text.Normalizer;
import java.util.Locale;

final class StatusMatrixStudentMatcher {

    private StatusMatrixStudentMatcher() {
    }

    static boolean matches(StatusMatrixStudentRow student, Long cohortId, Integer entryYear, String search) {
        if (cohortId != null && !cohortId.equals(student.getCohortId())) {
            return false;
        }
        if (entryYear != null && !entryYear.equals(student.getEntryYear())) {
            return false;
        }
        if (search == null || search.isBlank()) {
            return true;
        }
        String needle = normalized(search);
        return normalized(student.getLastname() + " " + student.getName()).contains(needle)
                || (student.getDocumentNumber() != null && student.getDocumentNumber().contains(search.trim()));
    }

    static String normalized(String value) {
        return value == null ? "" : Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }
}
