package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteData;
import com.red_escuela.backend.platform.domain.UpdateInstituteCommand;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.exception.InstituteAlreadyRegisteredException;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstituteEditor {

    private final PlatformInstituteRepository instituteRepository;

    public InstituteEditor(PlatformInstituteRepository instituteRepository) {
        this.instituteRepository = instituteRepository;
    }

    @Transactional
    public InstituteData edit(UpdateInstituteCommand command) {
        PlatformInstitute institute = instituteRepository.findByIdForUpdate(command.instituteId())
                .orElseThrow(() -> new InstituteNotFoundException(command.instituteId()));
        String name = command.name().strip();
        if (!name.equalsIgnoreCase(institute.getName()) && instituteRepository.existsByNameIgnoreCaseAndEnvironment(name, institute.getEnvironment())) {
            throw new InstituteAlreadyRegisteredException(name, institute.getEnvironment().name());
        }
        institute.rename(name, command.webAddress().strip());
        PlatformInstitute saved = instituteRepository.saveAndFlush(institute);
        return new InstituteData(saved.getId(), saved.getName(), saved.getWebAddress());
    }
}
