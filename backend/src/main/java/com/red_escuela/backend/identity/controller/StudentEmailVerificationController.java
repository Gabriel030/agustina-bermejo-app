package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.usecase.student.ResendStudentEmailVerificationUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentEmailVerificationController {

    private final ResendStudentEmailVerificationUseCase resendStudentEmailVerificationUseCase;

    public StudentEmailVerificationController(ResendStudentEmailVerificationUseCase resendStudentEmailVerificationUseCase) {
        this.resendStudentEmailVerificationUseCase = resendStudentEmailVerificationUseCase;
    }

    @PostMapping("/students/{id}/email-verification/resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @RequiresPermission(code = "identity.reset_student_password")
    public void resend(@PathVariable Long id) {
        resendStudentEmailVerificationUseCase.resend(id);
    }
}
