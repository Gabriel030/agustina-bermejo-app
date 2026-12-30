package com.red_escuela.backend.shared.module;

import java.time.LocalDate;

public record ExamRightContext(Long studentId, Long programEnrollmentId, Long subjectId, LocalDate courseworkApprovedOn) {
}
