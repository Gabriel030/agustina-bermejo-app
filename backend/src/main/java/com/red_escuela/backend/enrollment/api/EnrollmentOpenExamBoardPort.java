package com.red_escuela.backend.enrollment.api;

import java.util.Set;

public interface EnrollmentOpenExamBoardPort {

    Set<Long> findSubjectIdsWithOpenExamBoard(Long programEnrollmentId);
}
