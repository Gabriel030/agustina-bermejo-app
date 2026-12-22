package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import com.red_escuela.backend.platform.domain.BrandingCommandStatus;
import com.red_escuela.backend.platform.domain.DesiredBrandingCommand;
import com.red_escuela.backend.platform.entity.PlatformInstituteBrandingCommand;
import com.red_escuela.backend.platform.repository.PlatformInstituteBrandingCommandRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InstituteBrandingCommandResolver {

    private final PlatformInstituteBrandingCommandRepository commandRepository;

    public InstituteBrandingCommandResolver(PlatformInstituteBrandingCommandRepository commandRepository) {
        this.commandRepository = commandRepository;
    }

    @Transactional
    public void resolve(Long instituteId, List<BrandingCommandOutcome> outcomes, LocalDateTime now) {
        if (outcomes.isEmpty()) {
            return;
        }
        Map<Long, BrandingCommandOutcome> outcomesById = outcomes.stream()
                .collect(Collectors.toMap(BrandingCommandOutcome::commandId, Function.identity(), (first, second) -> second));
        for (PlatformInstituteBrandingCommand command : commandRepository.findByInstituteIdAndStatusOrderByIdAsc(instituteId, BrandingCommandStatus.PENDING)) {
            BrandingCommandOutcome outcome = outcomesById.get(command.getId());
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
    public List<DesiredBrandingCommand> desiredFor(Long instituteId) {
        return commandRepository.findByInstituteIdAndStatusOrderByIdAsc(instituteId, BrandingCommandStatus.PENDING).stream()
                .map(command -> new DesiredBrandingCommand(
                        command.getId(), command.getKind(), command.getAction(), command.getContentType(), command.getContent()))
                .toList();
    }
}
