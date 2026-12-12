package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;
import com.red_escuela.backend.evaluation.dto.ReturnGradeItemRequest;
import com.red_escuela.backend.evaluation.usecase.gradepublication.AuthorizeSectionGradeItemCommand;
import com.red_escuela.backend.evaluation.usecase.gradepublication.AuthorizeSectionGradeItemUseCase;
import com.red_escuela.backend.evaluation.usecase.gradepublication.PublishSectionGradeItemCommand;
import com.red_escuela.backend.evaluation.usecase.gradepublication.ReturnSectionGradeItemCommand;
import com.red_escuela.backend.evaluation.usecase.gradepublication.ReturnSectionGradeItemUseCase;
import com.red_escuela.backend.evaluation.usecase.gradepublication.SubmitSectionGradeItemForAuthorizationUseCase;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class GradePublicationAuthorizationController {

    private final SubmitSectionGradeItemForAuthorizationUseCase submitUseCase;
    private final AuthorizeSectionGradeItemUseCase authorizeUseCase;
    private final ReturnSectionGradeItemUseCase returnUseCase;
    private final CurrentInstructorService currentInstructorService;
    private final CurrentActorFinder currentActorFinder;

    public GradePublicationAuthorizationController(SubmitSectionGradeItemForAuthorizationUseCase submitUseCase,
                                                   AuthorizeSectionGradeItemUseCase authorizeUseCase,
                                                   ReturnSectionGradeItemUseCase returnUseCase,
                                                   CurrentInstructorService currentInstructorService,
                                                   CurrentActorFinder currentActorFinder) {
        this.submitUseCase = submitUseCase;
        this.authorizeUseCase = authorizeUseCase;
        this.returnUseCase = returnUseCase;
        this.currentInstructorService = currentInstructorService;
        this.currentActorFinder = currentActorFinder;
    }

    @PostMapping("/program-sections/{id}/grade-items/submit")
    @ResponseStatus(HttpStatus.OK)
    @RequiresPermission(code = "evaluation.publish_grades")
    public PublishedGradesSummary submitProgramSectionGradeItem(
            @PathVariable Long id, @Valid @RequestBody PublishGradeItemRequest request) {
        return submitUseCase.submitProgram(submitCommandOf(id, request));
    }

    @PostMapping("/course-sections/{id}/grade-items/submit")
    @ResponseStatus(HttpStatus.OK)
    @RequiresPermission(code = "evaluation.publish_grades")
    public PublishedGradesSummary submitCourseSectionGradeItem(
            @PathVariable Long id, @Valid @RequestBody PublishGradeItemRequest request) {
        return submitUseCase.submitCourse(submitCommandOf(id, request));
    }

    @PostMapping("/program-sections/{id}/grade-items/authorize")
    @ResponseStatus(HttpStatus.OK)
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public PublishedGradesSummary authorizeProgramSectionGradeItem(
            @PathVariable Long id, @Valid @RequestBody PublishGradeItemRequest request) {
        return authorizeUseCase.authorizeProgram(
                new AuthorizeSectionGradeItemCommand(id, currentActorFinder.currentPersonId(), request));
    }

    @PostMapping("/course-sections/{id}/grade-items/authorize")
    @ResponseStatus(HttpStatus.OK)
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public PublishedGradesSummary authorizeCourseSectionGradeItem(
            @PathVariable Long id, @Valid @RequestBody PublishGradeItemRequest request) {
        return authorizeUseCase.authorizeCourse(
                new AuthorizeSectionGradeItemCommand(id, currentActorFinder.currentPersonId(), request));
    }

    @PostMapping("/program-sections/{id}/grade-items/return")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public void returnProgramSectionGradeItem(
            @PathVariable Long id, @Valid @RequestBody ReturnGradeItemRequest request) {
        returnUseCase.returnProgram(
                new ReturnSectionGradeItemCommand(id, currentActorFinder.currentPersonId(), request));
    }

    @PostMapping("/course-sections/{id}/grade-items/return")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public void returnCourseSectionGradeItem(
            @PathVariable Long id, @Valid @RequestBody ReturnGradeItemRequest request) {
        returnUseCase.returnCourse(
                new ReturnSectionGradeItemCommand(id, currentActorFinder.currentPersonId(), request));
    }

    private PublishSectionGradeItemCommand submitCommandOf(Long sectionId, PublishGradeItemRequest request) {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return new PublishSectionGradeItemCommand(sectionId, instructor.getId(), instructor.getPerson().getId(), request);
    }
}
