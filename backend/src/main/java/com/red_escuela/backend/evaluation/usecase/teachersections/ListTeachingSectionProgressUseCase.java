package com.red_escuela.backend.evaluation.usecase.teachersections;

import com.red_escuela.backend.evaluation.dto.TeachingSectionProgressResponse;

import java.util.List;

public interface ListTeachingSectionProgressUseCase {

    List<TeachingSectionProgressResponse> listTeachingSectionProgress(Long instructorId);
}
