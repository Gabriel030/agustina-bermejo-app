package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.api.InstituteCredentialVerifier;
import com.red_escuela.backend.platform.entity.PlatformInstituteCredential;
import com.red_escuela.backend.platform.exception.InvalidInstituteCredentialException;
import com.red_escuela.backend.platform.repository.PlatformInstituteCredentialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstituteCredentialAuthenticator extends InstituteCredentialVerifier {

    private final PlatformInstituteCredentialRepository credentialRepository;
    private final InstituteCredentialHasher credentialHasher;

    public InstituteCredentialAuthenticator(PlatformInstituteCredentialRepository credentialRepository, InstituteCredentialHasher credentialHasher) {
        this.credentialRepository = credentialRepository;
        this.credentialHasher = credentialHasher;
    }

    @Transactional(readOnly = true)
    public Long authenticate(String rawCredential) {
        if (rawCredential == null || rawCredential.isBlank()) {
            throw new InvalidInstituteCredentialException();
        }
        return credentialRepository.findByTokenHashAndRevokedAtIsNull(credentialHasher.hash(rawCredential.strip()))
                .map(PlatformInstituteCredential::getInstituteId)
                .orElseThrow(InvalidInstituteCredentialException::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Long requireInstituteIdOf(String rawCredential) {
        return authenticate(rawCredential);
    }
}
