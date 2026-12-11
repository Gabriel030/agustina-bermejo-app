package com.red_escuela.backend.evaluation.usecase.teachersections;

import com.red_escuela.backend.evaluation.dto.TeachingSectionProgressResponse;
import com.red_escuela.backend.evaluation.specialist.TeachingSectionProgressReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListTeachingSectionProgressService implements ListTeachingSectionProgressUseCase {

    private final TeachingSectionProgressReader progressReader;

    public ListTeachingSectionProgressService(TeachingSectionProgressReader progressReader) {
        this.progressReader = progressReader;
    }

    @Override
    public List<TeachingSectionProgressResponse> listTeachingSectionProgress(Long instructorId) {
        return progressReader.read(instructorId);
    }
}
