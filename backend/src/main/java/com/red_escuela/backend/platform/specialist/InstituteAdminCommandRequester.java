package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.platform.domain.AdminCommandStatus;
import com.red_escuela.backend.platform.domain.AdminCommandType;
import com.red_escuela.backend.platform.domain.RequestInstituteAdminCommand;
import com.red_escuela.backend.platform.entity.PlatformInstituteAdmin;
import com.red_escuela.backend.platform.entity.PlatformInstituteAdminCommand;
import com.red_escuela.backend.platform.exception.AdminCommandAlreadyPendingException;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.exception.LastActiveAdminException;
import com.red_escuela.backend.platform.repository.PlatformInstituteAdminCommandRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteAdminRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import com.red_escuela.backend.shared.domain.EmailAddress;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class InstituteAdminCommandRequester {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteAdminRepository adminRepository;
    private final PlatformInstituteAdminCommandRepository commandRepository;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public InstituteAdminCommandRequester(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteAdminRepository adminRepository,
            PlatformInstituteAdminCommandRepository commandRepository,
            CurrentActorFinder currentActorFinder,
            Clock clock) {
        this.instituteRepository = instituteRepository;
        this.adminRepository = adminRepository;
        this.commandRepository = commandRepository;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public Long request(RequestInstituteAdminCommand command) {
        instituteRepository.findByIdForUpdate(command.instituteId()).orElseThrow(() -> new InstituteNotFoundException(command.instituteId()));
        return enqueue(command).getId();
    }

    @Transactional
    public void requestFirstAdmin(Long instituteId, RequestInstituteAdminCommand command) {
        enqueue(new RequestInstituteAdminCommand(
                instituteId, AdminCommandType.CREATE, command.firstName(), command.lastName(), command.email(),
                command.documentType(), command.documentNumber()));
    }

    private PlatformInstituteAdminCommand enqueue(RequestInstituteAdminCommand command) {
        String email = EmailAddress.of(command.email()).value();
        if (commandRepository.existsByInstituteIdAndEmailIgnoreCaseAndStatusAndType(
                command.instituteId(), email, AdminCommandStatus.PENDING, command.type())) {
            throw new AdminCommandAlreadyPendingException(email);
        }
        if (command.type() == AdminCommandType.DEACTIVATE) {
            requireAnotherActiveAdmin(command.instituteId(), email);
        }
        Long actorPersonId = currentActorFinder.currentPersonId();
        LocalDateTime now = LocalDateTime.now(clock);
        PlatformInstituteAdminCommand created = switch (command.type()) {
            case CREATE -> PlatformInstituteAdminCommand.create(
                    command.instituteId(), command.firstName().strip(), command.lastName().strip(), email,
                    command.documentType(), command.documentNumber().strip(), actorPersonId, now);
            case DEACTIVATE -> PlatformInstituteAdminCommand.deactivate(command.instituteId(), email, actorPersonId, now);
            case RESEND_ACCESS -> PlatformInstituteAdminCommand.resendAccess(command.instituteId(), email, actorPersonId, now);
        };
        return commandRepository.saveAndFlush(created);
    }

    private void requireAnotherActiveAdmin(Long instituteId, String email) {
        boolean anotherActive = adminRepository.findByInstituteIdOrderByFullNameAsc(instituteId).stream()
                .anyMatch(admin -> admin.isActive() && !admin.getEmail().equalsIgnoreCase(email));
        if (!anotherActive) {
            throw new LastActiveAdminException();
        }
    }
}
