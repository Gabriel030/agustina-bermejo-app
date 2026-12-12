package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.specialist.SectionGradeItemReturner;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReturnSectionGradeItemService implements ReturnSectionGradeItemUseCase {

    private final SectionGradeItemReturner returner;

    public ReturnSectionGradeItemService(SectionGradeItemReturner returner) {
        this.returner = returner;
    }

    @Override
    public void returnProgram(ReturnSectionGradeItemCommand command) {
        returner.returnProgramSection(command.sectionId(), command.actorPersonId(), command.request());
    }

    @Override
    public void returnCourse(ReturnSectionGradeItemCommand command) {
        returner.returnCourseSection(command.sectionId(), command.actorPersonId(), command.request());
    }
}
