package com.red_escuela.backend.evaluation.usecase.gradepublication;

import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;
import com.red_escuela.backend.evaluation.specialist.SectionGradeItemSubmitter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SubmitSectionGradeItemForAuthorizationService implements SubmitSectionGradeItemForAuthorizationUseCase {

    private final SectionGradeItemSubmitter submitter;

    public SubmitSectionGradeItemForAuthorizationService(SectionGradeItemSubmitter submitter) {
        this.submitter = submitter;
    }

    @Override
    public PublishedGradesSummary submitProgram(PublishSectionGradeItemCommand command) {
        return submitter.submitProgramSection(
                command.sectionId(), command.instructorId(), command.publisherPersonId(), command.request());
    }

    @Override
    public PublishedGradesSummary submitCourse(PublishSectionGradeItemCommand command) {
        return submitter.submitCourseSection(
                command.sectionId(), command.instructorId(), command.publisherPersonId(), command.request());
    }
}
