package com.red_escuela.backend.reports.usecase.studentroster;

import com.red_escuela.backend.reports.dto.StudentRosterResponse;

public interface GetStudentRosterUseCase {

    StudentRosterResponse getStudentRoster(StudentRosterFilter filter, int page, int size);
}
