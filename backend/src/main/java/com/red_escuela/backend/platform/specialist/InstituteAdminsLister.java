package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstituteAdminsView;
import com.red_escuela.backend.platform.entity.PlatformInstituteAdminCommand;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstituteAdminCommandRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteAdminRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class InstituteAdminsLister {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteAdminRepository adminRepository;
    private final PlatformInstituteAdminCommandRepository commandRepository;

    public InstituteAdminsLister(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteAdminRepository adminRepository,
            PlatformInstituteAdminCommandRepository commandRepository) {
        this.instituteRepository = instituteRepository;
        this.adminRepository = adminRepository;
        this.commandRepository = commandRepository;
    }

    @Transactional(readOnly = true)
    public InstituteAdminsView list(Long instituteId) {
        if (!instituteRepository.existsById(instituteId)) {
            throw new InstituteNotFoundException(instituteId);
        }
        List<InstituteAdminsView.AdminRow> admins = adminRepository.findByInstituteIdOrderByFullNameAsc(instituteId).stream()
                .map(admin -> new InstituteAdminsView.AdminRow(admin.getEmail(), admin.getFullName(), admin.isActive(), admin.getReportedAt()))
                .toList();
        List<InstituteAdminsView.CommandRow> commands = commandRepository.findTop20ByInstituteIdOrderByIdDesc(instituteId).stream()
                .map(InstituteAdminsLister::rowOf)
                .toList();
        return new InstituteAdminsView(admins, commands);
    }

    private static InstituteAdminsView.CommandRow rowOf(PlatformInstituteAdminCommand command) {
        String fullName = command.getFirstName() == null ? null : command.getFirstName() + " " + command.getLastName();
        return new InstituteAdminsView.CommandRow(
                command.getId(), command.getType(), command.getEmail(), fullName, command.getStatus(),
                command.getRequestedAt(), command.getResolvedAt(), command.getRejectionCode());
    }
}
