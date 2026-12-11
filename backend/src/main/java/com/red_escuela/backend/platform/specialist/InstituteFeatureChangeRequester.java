package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.platform.domain.InstituteFeatureChangeEntry;
import com.red_escuela.backend.platform.domain.InstituteFeatureChangeStatus;
import com.red_escuela.backend.platform.domain.RequestInstituteFeatureChangeCommand;
import com.red_escuela.backend.platform.entity.PlatformInstituteFeatureChange;
import com.red_escuela.backend.platform.entity.PlatformInstituteModule;
import com.red_escuela.backend.platform.exception.FeatureAlreadyInRequestedStateException;
import com.red_escuela.backend.platform.exception.FeatureChangeNotSupportedFromPanelException;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstituteFeatureChangeRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteModuleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class InstituteFeatureChangeRequester {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteModuleRepository moduleRepository;
    private final PlatformInstituteFeatureChangeRepository changeRepository;
    private final FeatureChangeReasonValidator reasonValidator;
    private final InstituteFeatureChangeEntryReader entryReader;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public InstituteFeatureChangeRequester(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteModuleRepository moduleRepository,
            PlatformInstituteFeatureChangeRepository changeRepository,
            FeatureChangeReasonValidator reasonValidator,
            InstituteFeatureChangeEntryReader entryReader,
            CurrentActorFinder currentActorFinder,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.moduleRepository = moduleRepository;
        this.changeRepository = changeRepository;
        this.reasonValidator = reasonValidator;
        this.entryReader = entryReader;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public InstituteFeatureChangeEntry request(RequestInstituteFeatureChangeCommand command) {
        if (command.code().hasMode()) {
            throw new FeatureChangeNotSupportedFromPanelException(command.code());
        }
        String reason = reasonValidator.requireValidReason(command.reason());
        instituteRepository.findByIdForUpdate(command.instituteId()).orElseThrow(() -> new InstituteNotFoundException(command.instituteId()));
        String code = command.code().name();
        Optional<PlatformInstituteFeatureChange> pending = changeRepository
                .findByInstituteIdAndCodeAndStatus(command.instituteId(), code, InstituteFeatureChangeStatus.PENDING);
        if (pending.isEmpty() && reportedAs(command.instituteId(), code, command.enabled())) {
            throw new FeatureAlreadyInRequestedStateException(command.code());
        }
        LocalDateTime now = LocalDateTime.now(clock);
        pending.ifPresent(previous -> previous.supersede(now));
        changeRepository.flush();
        PlatformInstituteFeatureChange change = changeRepository.saveAndFlush(PlatformInstituteFeatureChange.request(
                command.instituteId(), code, command.enabled(), reason, currentActorFinder.currentPersonId(), now));
        return entryReader.read(change);
    }

    private boolean reportedAs(Long instituteId, String code, boolean enabled) {
        return moduleRepository.findByInstituteId(instituteId).stream()
                .filter(module -> module.getCode().equals(code))
                .findFirst()
                .map(PlatformInstituteModule::isEnabled)
                .map(reportedEnabled -> reportedEnabled == enabled)
                .orElse(false);
    }
}
