package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.red_escuela.backend.evaluation.dto.MyExamFeeResponse;
import com.red_escuela.backend.evaluation.usecase.examboard.GetMyExamFeesUseCase;
import java.util.List;

@RestController
@RequestMapping("/me")
public class MeExamFeeController {

    private final CurrentStudentService currentStudentService;
    private final GetMyExamFeesUseCase getMyExamFees;

    public MeExamFeeController(CurrentStudentService currentStudentService, GetMyExamFeesUseCase getMyExamFees) {
        this.currentStudentService = currentStudentService;
        this.getMyExamFees = getMyExamFees;
    }

    @GetMapping("/exam-board-registrations/exam-fees")
    public List<MyExamFeeResponse> mine() {
        return getMyExamFees.get(currentStudentService.resolveCurrentStudent().getId());
    }
}
