package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.usecase.emailverification.ResendOwnEmailVerificationUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OwnEmailVerificationController {

    private final ResendOwnEmailVerificationUseCase resendOwnEmailVerificationUseCase;

    public OwnEmailVerificationController(ResendOwnEmailVerificationUseCase resendOwnEmailVerificationUseCase) {
        this.resendOwnEmailVerificationUseCase = resendOwnEmailVerificationUseCase;
    }

    @PostMapping("/me/email-verification/resend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resend() {
        resendOwnEmailVerificationUseCase.resend();
    }
}
