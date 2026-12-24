package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.CreateManualExamBoardRegistrationRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationResponse;
import com.red_escuela.backend.evaluation.usecase.examboard.CreateManualExamBoardRegistrationCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.CreateManualExamBoardRegistrationUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ManualExamBoardRegistrationController {

    private final CreateManualExamBoardRegistrationUseCase createManualExamBoardRegistrationUseCase;

    public ManualExamBoardRegistrationController(CreateManualExamBoardRegistrationUseCase createManualExamBoardRegistrationUseCase) {
        this.createManualExamBoardRegistrationUseCase = createManualExamBoardRegistrationUseCase;
    }

    @PostMapping("/exam-boards/{id}/manual-registrations")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "evaluation.manage_exam_boards")
    public ExamBoardRegistrationResponse register(@PathVariable Long id,
                                                  @Valid @RequestBody CreateManualExamBoardRegistrationRequest request) {
        return createManualExamBoardRegistrationUseCase.create(new CreateManualExamBoardRegistrationCommand(id, request));
    }
}
