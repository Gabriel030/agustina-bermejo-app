package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.InstitutionBrandingApplier;
import com.red_escuela.backend.platform.domain.BrandingCommandAction;
import com.red_escuela.backend.platform.domain.BrandingCommandStatus;
import com.red_escuela.backend.platform.domain.RequestInstituteBrandingCommand;
import com.red_escuela.backend.platform.entity.PlatformInstituteBrandingCommand;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstituteBrandingCommandRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class InstituteBrandingCommandRequester {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteBrandingCommandRepository commandRepository;
    private final InstitutionBrandingApplier brandingApplier;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public InstituteBrandingCommandRequester(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteBrandingCommandRepository commandRepository,
            InstitutionBrandingApplier brandingApplier,
            CurrentActorFinder currentActorFinder,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.commandRepository = commandRepository;
        this.brandingApplier = brandingApplier;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public Long request(RequestInstituteBrandingCommand command) {
        instituteRepository.findByIdForUpdate(command.instituteId()).orElseThrow(() -> new InstituteNotFoundException(command.instituteId()));
        PlatformInstituteBrandingCommand created = create(command);
        commandRepository.deleteByInstituteIdAndKindAndStatus(command.instituteId(), command.kind(), BrandingCommandStatus.PENDING);
        return commandRepository.saveAndFlush(created).getId();
    }

    private PlatformInstituteBrandingCommand create(RequestInstituteBrandingCommand command) {
        Long actorPersonId = currentActorFinder.currentPersonId();
        LocalDateTime now = LocalDateTime.now(clock);
        if (command.action() == BrandingCommandAction.REMOVE) {
            return PlatformInstituteBrandingCommand.remove(command.instituteId(), command.kind(), actorPersonId, now);
        }
        String contentType = brandingApplier.validate(command.kind().name(), command.content());
        return PlatformInstituteBrandingCommand.set(command.instituteId(), command.kind(), contentType, command.content(), actorPersonId, now);
    }
}
