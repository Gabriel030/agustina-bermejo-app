package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InvitationTemporaryPasswordValidityReader {

    public static final int DEFAULT_DAYS = 7;

    private final InstitutionRepository institutionRepository;

    public InvitationTemporaryPasswordValidityReader(InstitutionRepository institutionRepository) {
        this.institutionRepository = institutionRepository;
    }

    @Transactional(readOnly = true)
    public int readDays() {
        return institutionRepository.findAll().stream().findFirst()
                .map(Institution::getInvitationTemporaryPasswordValidityDays)
                .orElse(DEFAULT_DAYS);
    }
}
