package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.evaluation.dto.ClosureReasonRequest;
import com.red_escuela.backend.evaluation.dto.CorrectExamBoardFinalGradeRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.usecase.examboard.AuthorizeExamBoardGradeChangeCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.AuthorizeExamBoardGradeChangeUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.CorrectExamBoardFinalGradeCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.CorrectExamBoardFinalGradeUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.ListExamBoardGradeChangesUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.RejectExamBoardGradeChangeCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.RejectExamBoardGradeChangeUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ExamBoardGradeChangeController {

    private final ListExamBoardGradeChangesUseCase listGradeChanges;
    private final CorrectExamBoardFinalGradeUseCase correctFinalGrade;
    private final AuthorizeExamBoardGradeChangeUseCase authorizeGradeChange;
    private final RejectExamBoardGradeChangeUseCase rejectGradeChange;
    private final CurrentInstructorService currentInstructorService;

    public ExamBoardGradeChangeController(ListExamBoardGradeChangesUseCase listGradeChanges,
                                          CorrectExamBoardFinalGradeUseCase correctFinalGrade,
                                          AuthorizeExamBoardGradeChangeUseCase authorizeGradeChange,
                                          RejectExamBoardGradeChangeUseCase rejectGradeChange,
                                          CurrentInstructorService currentInstructorService) {
        this.listGradeChanges = listGradeChanges;
        this.correctFinalGrade = correctFinalGrade;
        this.authorizeGradeChange = authorizeGradeChange;
        this.rejectGradeChange = rejectGradeChange;
        this.currentInstructorService = currentInstructorService;
    }

    @GetMapping("/exam-boards/{id}/grade-changes")
    @RequiresPermission(code = "evaluation.read_exam_boards")
    public List<ExamBoardGradeChangeResponse> list(@PathVariable Long id) {
        return listGradeChanges.list(id);
    }

    @PostMapping("/exam-boards/{id}/registrations/{registrationId}/final-correction")
    @RequiresPermission(code = "evaluation.record_exam_board_final_grades")
    public ExamBoardGradeChangeResponse correctFinalGrade(@PathVariable Long id, @PathVariable Long registrationId,
                                                          @Valid @RequestBody CorrectExamBoardFinalGradeRequest request) {
        return correctFinalGrade.correct(new CorrectExamBoardFinalGradeCommand(id, registrationId,
                currentInstructorService.resolveCurrentInstructor().getId(), request.newScore(), request.reason()));
    }

    @PostMapping("/exam-boards/{id}/grade-changes/{changeId}/authorize")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public ExamBoardGradeChangeResponse authorize(@PathVariable Long id, @PathVariable Long changeId) {
        return authorizeGradeChange.authorize(new AuthorizeExamBoardGradeChangeCommand(id, changeId));
    }

    @PostMapping("/exam-boards/{id}/grade-changes/{changeId}/reject")
    @RequiresPermission(code = "evaluation.authorize_grade_publication")
    public ExamBoardGradeChangeResponse reject(@PathVariable Long id, @PathVariable Long changeId,
                                               @Valid @RequestBody ClosureReasonRequest request) {
        return rejectGradeChange.reject(new RejectExamBoardGradeChangeCommand(id, changeId, request.reason()));
    }
}
