package com.red_escuela.backend.identity.usecase.person;

import com.red_escuela.backend.identity.service.AvatarUploadTransaction;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RemoveAvatarService implements RemoveAvatarUseCase {

    private final AvatarUploadTransaction avatarUploadTransaction;

    public RemoveAvatarService(AvatarUploadTransaction avatarUploadTransaction) {
        this.avatarUploadTransaction = avatarUploadTransaction;
    }

    @Override
    public void remove() {
        avatarUploadTransaction.remove();
    }
}
