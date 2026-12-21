package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.AdminCommandOutcome;
import com.red_escuela.backend.platform.domain.AdminCommandStatus;
import com.red_escuela.backend.platform.domain.DesiredAdminCommand;
import com.red_escuela.backend.platform.entity.PlatformInstituteAdminCommand;
import com.red_escuela.backend.platform.repository.PlatformInstituteAdminCommandRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InstituteAdminCommandResolver {

    private final PlatformInstituteAdminCommandRepository commandRepository;

    public InstituteAdminCommandResolver(PlatformInstituteAdminCommandRepository commandRepository) {
        this.commandRepository = commandRepository;
    }

    @Transactional
    public void resolve(Long instituteId, List<AdminCommandOutcome> outcomes, LocalDateTime now) {
        if (outcomes.isEmpty()) {
            return;
        }
        Map<Long, AdminCommandOutcome> outcomesById = outcomes.stream()
                .collect(Collectors.toMap(AdminCommandOutcome::commandId, Function.identity(), (first, second) -> second));
        for (PlatformInstituteAdminCommand command : commandRepository.findByInstituteIdAndStatusOrderByIdAsc(instituteId, AdminCommandStatus.PENDING)) {
            AdminCommandOutcome outcome = outcomesById.get(command.getId());
            if (outcome == null) {
                continue;
            }
            if (outcome.applied()) {
                command.markApplied(now);
            } else {
                command.markRejected(now, outcome.rejectionCode());
            }
        }
    }

    @Transactional(readOnly = true)
    public List<DesiredAdminCommand> desiredFor(Long instituteId) {
        return commandRepository.findByInstituteIdAndStatusOrderByIdAsc(instituteId, AdminCommandStatus.PENDING).stream()
                .map(command -> new DesiredAdminCommand(
                        command.getId(), command.getType(), command.getFirstName(), command.getLastName(), command.getEmail(),
                        command.getDocumentType(), command.getDocumentNumber()))
                .toList();
    }
}
