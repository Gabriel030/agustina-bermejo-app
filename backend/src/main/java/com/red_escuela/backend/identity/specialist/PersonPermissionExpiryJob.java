package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class PersonPermissionExpiryJob {

    private final PersonPermissionExtensionRepository extensionRepository;
    private final PersonPermissionArchiver archiver;
    private final Clock clock;

    public PersonPermissionExpiryJob(PersonPermissionExtensionRepository extensionRepository,
                                     PersonPermissionArchiver archiver, Clock clock) {
        this.extensionRepository = extensionRepository;
        this.archiver = archiver;
        this.clock = clock;
    }

    @Transactional
    public int archiveExpiredExtensions() {
        List<PersonPermissionExtension> expired = extensionRepository
                .findByRevokedAtIsNullAndExpiresAtLessThanEqual(LocalDateTime.now(clock));
        expired.forEach(archiver::archiveExpired);
        return expired.size();
    }
}
