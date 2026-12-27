package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationEligibilityResponse;
import com.red_escuela.backend.evaluation.usecase.examboard.GetExamBoardRegistrationEligibilityCommand;
import com.red_escuela.backend.evaluation.usecase.examboard.GetExamBoardRegistrationEligibilityUseCase;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me")
public class MeExamBoardRegistrationEligibilityController {

    private final CurrentStudentService currentStudentService;
    private final GetExamBoardRegistrationEligibilityUseCase getExamBoardRegistrationEligibility;

    public MeExamBoardRegistrationEligibilityController(CurrentStudentService currentStudentService,
                                                        GetExamBoardRegistrationEligibilityUseCase getExamBoardRegistrationEligibility) {
        this.currentStudentService = currentStudentService;
        this.getExamBoardRegistrationEligibility = getExamBoardRegistrationEligibility;
    }

    @GetMapping("/exam-boards/registration-eligibility")
    public ExamBoardRegistrationEligibilityResponse registrationEligibility(@RequestParam Long examBoardId, @RequestParam Long programSectionEnrollmentId) {
        Student student = currentStudentService.resolveCurrentStudent();
        return getExamBoardRegistrationEligibility.get(
                new GetExamBoardRegistrationEligibilityCommand(student.getId(), examBoardId, programSectionEnrollmentId));
    }
}
