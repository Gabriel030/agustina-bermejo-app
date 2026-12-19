package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.platform.domain.RegenerateInstituteCredentialCommand;
import com.red_escuela.backend.platform.domain.RegeneratedInstituteCredential;
import com.red_escuela.backend.platform.entity.PlatformInstituteCredential;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstituteCredentialRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class InstituteCredentialRegenerator {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteCredentialRepository credentialRepository;
    private final InstituteCredentialGenerator credentialGenerator;
    private final InstituteCredentialHasher credentialHasher;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public InstituteCredentialRegenerator(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteCredentialRepository credentialRepository,
            InstituteCredentialGenerator credentialGenerator,
            InstituteCredentialHasher credentialHasher,
            CurrentActorFinder currentActorFinder,
            AuditTrail auditTrail,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.credentialRepository = credentialRepository;
        this.credentialGenerator = credentialGenerator;
        this.credentialHasher = credentialHasher;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public RegeneratedInstituteCredential regenerate(RegenerateInstituteCredentialCommand command) {
        if (!instituteRepository.existsById(command.instituteId())) {
            throw new InstituteNotFoundException(command.instituteId());
        }
        LocalDateTime now = LocalDateTime.now(clock);
        List<PlatformInstituteCredential> active = credentialRepository.findByInstituteIdAndRevokedAtIsNull(command.instituteId());
        active.forEach(credential -> credential.revoke(now));
        String credential = credentialGenerator.generate();
        credentialRepository.saveAllAndFlush(active);
        credentialRepository.save(PlatformInstituteCredential.issue(
                command.instituteId(), credentialHasher.hash(credential), now, currentActorFinder.currentPersonId()));
        auditTrail.record(new AuditRecord(
                AuditAction.INSTITUTE_CREDENTIAL_REGENERATED,
                AuditEntityType.PLATFORM_INSTITUTE,
                command.instituteId(),
                String.valueOf(active.size()),
                "1",
                command.reason().strip()));
        return new RegeneratedInstituteCredential(command.instituteId(), credential);
    }
}
