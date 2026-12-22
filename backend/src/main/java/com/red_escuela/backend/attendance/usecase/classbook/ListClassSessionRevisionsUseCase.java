package com.red_escuela.backend.attendance.usecase.classbook;

import com.red_escuela.backend.attendance.dto.ClassSessionRevisionResponse;

import java.util.List;

public interface ListClassSessionRevisionsUseCase {
    List<ClassSessionRevisionResponse> listClassSessionRevisions(ListClassSessionRevisionsCommand command);
}
