package com.red_escuela.backend.identity.usecase.auth;

import com.red_escuela.backend.identity.dto.GoogleRegisterRequest;
import com.red_escuela.backend.identity.dto.AuthTokens;
import com.red_escuela.backend.identity.service.GoogleStudentRegistrationTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RegisterWithGoogleService implements RegisterWithGoogleUseCase {
    private final GoogleStudentRegistrationTransaction googleStudentRegistrationTransaction;

    public RegisterWithGoogleService(GoogleStudentRegistrationTransaction googleStudentRegistrationTransaction) {
        this.googleStudentRegistrationTransaction = googleStudentRegistrationTransaction;
    }

    @Override
    public AuthTokens register(GoogleRegisterRequest request) {
        return googleStudentRegistrationTransaction.register(request);
    }
}
