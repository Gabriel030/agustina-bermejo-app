package com.red_escuela.backend.evaluation.usecase.teachersections;

import com.red_escuela.backend.evaluation.dto.TeacherCurrentSectionsPageResponse;

public interface ListTeacherCurrentSectionsUseCase {

    TeacherCurrentSectionsPageResponse list(ListTeacherCurrentSectionsCommand command);
}
