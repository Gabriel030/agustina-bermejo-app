package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.api.InstituteDirectory;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.model.InstituteReference;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InstituteDirectoryReader extends InstituteDirectory {

    private final PlatformInstituteRepository instituteRepository;

    public InstituteDirectoryReader(PlatformInstituteRepository instituteRepository) {
        this.instituteRepository = instituteRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InstituteReference> listInstitutes() {
        return instituteRepository.findAll(Sort.by("name")).stream()
                .map(InstituteDirectoryReader::referenceOf)
                .toList();
    }

    private static InstituteReference referenceOf(PlatformInstitute institute) {
        return new InstituteReference(institute.getId(), institute.getName(), institute.getEnvironment().name());
    }
}
