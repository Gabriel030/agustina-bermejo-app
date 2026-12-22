package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.BrandingImageKind;
import com.red_escuela.backend.platform.domain.BrandingRequestState;
import com.red_escuela.backend.platform.domain.InstituteBrandingStatus;
import com.red_escuela.backend.platform.entity.PlatformInstituteBrandingCommand;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstituteBrandingCommandRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
public class InstituteBrandingStatusLister {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteBrandingCommandRepository commandRepository;

    public InstituteBrandingStatusLister(PlatformInstituteRepository instituteRepository, PlatformInstituteBrandingCommandRepository commandRepository) {
        this.instituteRepository = instituteRepository;
        this.commandRepository = commandRepository;
    }

    @Transactional(readOnly = true)
    public List<InstituteBrandingStatus> list(Long instituteId) {
        if (!instituteRepository.existsById(instituteId)) {
            throw new InstituteNotFoundException(instituteId);
        }
        return Arrays.stream(BrandingImageKind.values()).map(kind -> statusOf(instituteId, kind)).toList();
    }

    private InstituteBrandingStatus statusOf(Long instituteId, BrandingImageKind kind) {
        return commandRepository.findFirstByInstituteIdAndKindOrderByIdDesc(instituteId, kind)
                .map(InstituteBrandingStatusLister::statusOf)
                .orElseGet(() -> InstituteBrandingStatus.withoutCommand(kind));
    }

    private static InstituteBrandingStatus statusOf(PlatformInstituteBrandingCommand command) {
        BrandingRequestState state = BrandingRequestState.valueOf(command.getStatus().name());
        return new InstituteBrandingStatus(
                command.getKind(), state, command.getAction(), command.getRequestedAt(), command.getResolvedAt(), command.getRejectionCode());
    }
}
