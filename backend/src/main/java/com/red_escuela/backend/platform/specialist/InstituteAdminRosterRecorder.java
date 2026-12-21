package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.ReportedAdmin;
import com.red_escuela.backend.platform.entity.PlatformInstituteAdmin;
import com.red_escuela.backend.platform.repository.PlatformInstituteAdminRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InstituteAdminRosterRecorder {

    private final PlatformInstituteAdminRepository adminRepository;

    public InstituteAdminRosterRecorder(PlatformInstituteAdminRepository adminRepository) {
        this.adminRepository = adminRepository;
    }

    @Transactional
    public void record(Long instituteId, List<ReportedAdmin> reported, LocalDateTime now) {
        Map<String, PlatformInstituteAdmin> known = new HashMap<>(adminRepository.findByInstituteIdOrderByFullNameAsc(instituteId).stream()
                .collect(Collectors.toMap(PlatformInstituteAdmin::getEmail, Function.identity())));
        Set<String> reportedEmails = reported.stream().map(ReportedAdmin::email).collect(Collectors.toSet());
        for (ReportedAdmin admin : reported) {
            PlatformInstituteAdmin existing = known.get(admin.email());
            if (existing == null) {
                adminRepository.save(PlatformInstituteAdmin.report(instituteId, admin.email(), admin.fullName(), admin.active(), now));
            } else {
                existing.update(admin.fullName(), admin.active(), now);
            }
        }
        known.values().stream().filter(admin -> !reportedEmails.contains(admin.getEmail())).forEach(adminRepository::delete);
    }
}
