package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.exception.InstitutionNotFoundException;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InvitationTemporaryPasswordValidityWriter {

    private final InstitutionRepository institutionRepository;

    public InvitationTemporaryPasswordValidityWriter(InstitutionRepository institutionRepository) {
        this.institutionRepository = institutionRepository;
    }

    @Transactional
    public int writeDays(int days) {
        Institution institution = institutionRepository.findAll().stream().findFirst()
                .orElseThrow(InstitutionNotFoundException::new);
        institution.setInvitationTemporaryPasswordValidityDays(days);
        institutionRepository.save(institution);
        return days;
    }
}
