package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.platform.domain.HealthStatus;
import com.red_escuela.backend.platform.domain.RegisterInstituteCommand;
import com.red_escuela.backend.platform.domain.RegisteredInstitute;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.entity.PlatformInstituteCredential;
import com.red_escuela.backend.platform.exception.InstituteAlreadyRegisteredException;
import com.red_escuela.backend.platform.repository.PlatformInstituteCredentialRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class InstituteRegistrar {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteCredentialRepository credentialRepository;
    private final InstituteCredentialGenerator credentialGenerator;
    private final InstituteCredentialHasher credentialHasher;
    private final InstituteOverviewAssembler overviewAssembler;
    private final CurrentActorFinder currentActorFinder;
    private final InstituteAdminCommandRequester adminCommandRequester;
    private final Clock clock;

    public InstituteRegistrar(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteCredentialRepository credentialRepository,
            InstituteCredentialGenerator credentialGenerator,
            InstituteCredentialHasher credentialHasher,
            InstituteOverviewAssembler overviewAssembler,
            CurrentActorFinder currentActorFinder,
            InstituteAdminCommandRequester adminCommandRequester,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.credentialRepository = credentialRepository;
        this.credentialGenerator = credentialGenerator;
        this.credentialHasher = credentialHasher;
        this.overviewAssembler = overviewAssembler;
        this.currentActorFinder = currentActorFinder;
        this.adminCommandRequester = adminCommandRequester;
        this.clock = clock;
    }

    @Transactional
    public RegisteredInstitute register(RegisterInstituteCommand command) {
        String name = command.name().strip();
        if (instituteRepository.existsByNameIgnoreCaseAndEnvironment(name, command.environment())) {
            throw new InstituteAlreadyRegisteredException(name, command.environment().name());
        }
        Long actorPersonId = currentActorFinder.currentPersonId();
        LocalDateTime now = LocalDateTime.now(clock);
        PlatformInstitute institute = instituteRepository.saveAndFlush(
                PlatformInstitute.register(name, command.webAddress().strip(), command.environment(), hostLabelOf(command), now, actorPersonId));
        String credential = credentialGenerator.generate();
        credentialRepository.save(PlatformInstituteCredential.issue(institute.getId(), credentialHasher.hash(credential), now, actorPersonId));
        if (command.firstAdmin() != null) {
            adminCommandRequester.requestFirstAdmin(institute.getId(), command.firstAdmin());
        }
        return new RegisteredInstitute(overviewAssembler.assemble(institute, List.of(), List.of(), HealthStatus.neverReported(now), null), credential);
    }

    private static String hostLabelOf(RegisterInstituteCommand command) {
        String hostLabel = command.hostLabel();
        if (hostLabel == null || hostLabel.isBlank()) {
            return null;
        }
        return hostLabel.strip();
    }
}
