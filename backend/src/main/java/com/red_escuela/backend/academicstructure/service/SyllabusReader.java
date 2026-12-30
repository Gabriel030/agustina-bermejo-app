package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.dto.SyllabusVersionResponse;
import com.red_escuela.backend.academicstructure.dto.SyllabusVersionSummaryResponse;
import com.red_escuela.backend.academicstructure.dto.SyllabusViewResponse;
import com.red_escuela.backend.academicstructure.entity.Syllabus;
import com.red_escuela.backend.academicstructure.entity.SyllabusRelation;
import com.red_escuela.backend.academicstructure.entity.SyllabusVersion;
import com.red_escuela.backend.academicstructure.exception.SyllabusNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SyllabusVersionNotFoundException;
import com.red_escuela.backend.academicstructure.repository.SyllabusRepository;
import com.red_escuela.backend.shared.permission.PermissionGate;
import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SyllabusReader {

    private final SyllabusRepository syllabusRepository;
    private final SyllabusHolderDirectory holderDirectory;

    private final PermissionGate permissionGate;

    public SyllabusReader(SyllabusRepository syllabusRepository, SyllabusHolderDirectory holderDirectory,
                          PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
        this.syllabusRepository = syllabusRepository;
        this.holderDirectory = holderDirectory;
    }

    @Transactional(readOnly = true)
    public SyllabusViewResponse view(SyllabusOwnerReference reference) {
        SyllabusHolderDirectory.Holder holder = holderDirectory.resolve(reference);
        if (holder.syllabusId() == null) {
            return SyllabusViewResponse.withoutSyllabus();
        }
        Syllabus syllabus = syllabusRepository.findById(holder.syllabusId()).orElseThrow();
        return viewOf(syllabus, reference);
    }

    @Transactional(readOnly = true)
    public SyllabusVersionResponse version(SyllabusOwnerReference reference, int versionNumber) {
        SyllabusHolderDirectory.Holder holder = holderDirectory.resolve(reference);
        if (holder.syllabusId() == null) {
            throw new SyllabusNotFoundException(reference);
        }
        Syllabus syllabus = syllabusRepository.findById(holder.syllabusId()).orElseThrow();
        boolean manager = canManage(reference);
        boolean owner = syllabus.isOwnedBy(reference.kind(), reference.id());
        SyllabusVersion version = syllabus.version(versionNumber)
                .filter(candidate -> isVisible(syllabus, candidate, owner, manager))
                .orElseThrow(() -> new SyllabusVersionNotFoundException(syllabus.getId(), versionNumber));
        return SyllabusVersionResponse.from(version);
    }

    SyllabusViewResponse viewOf(Syllabus syllabus, SyllabusOwnerReference reference) {
        boolean owner = syllabus.isOwnedBy(reference.kind(), reference.id());
        SyllabusRelation relation = owner ? SyllabusRelation.OWN : SyllabusRelation.ASSOCIATED;
        String originName = holderDirectory.nameOf(syllabus.getOriginKind(), syllabus.getOriginId());
        SyllabusViewResponse.SyllabusOriginResponse origin = new SyllabusViewResponse.SyllabusOriginResponse(syllabus.getOriginKind().name(),
                syllabus.getOriginId(), originName);
        long pointing = holderDirectory.countPointingTo(syllabus.getOriginKind(), syllabus.getId());
        int sharedByCount = (int) Math.max(0, pointing - 1);
        SyllabusVersionResponse current = syllabus.currentVersion().map(SyllabusVersionResponse::from).orElse(null);
        boolean manager = canManage(reference);
        SyllabusVersionResponse draft = owner && manager ? syllabus.draft().map(SyllabusVersionResponse::from).orElse(null) : null;
        List<SyllabusVersionSummaryResponse> versions = syllabus.getVersions().stream()
                .filter(version -> isVisible(syllabus, version, owner, manager)).map(SyllabusVersionSummaryResponse::from).toList();
        return new SyllabusViewResponse(syllabus.getId(), relation.name(), origin, sharedByCount, current, draft, versions);
    }

    private boolean isVisible(Syllabus syllabus, SyllabusVersion version, boolean owner, boolean manager) {
        if (manager) {
            return owner || version.isPublished();
        }
        return syllabus.currentVersion().map(current -> current.getVersionNumber() == version.getVersionNumber()).orElse(false);
    }

    private boolean canManage(SyllabusOwnerReference reference) {
        String permission = switch (reference.kind()) {
            case SUBJECT -> "academicstructure.manage_subjects";
            case COURSE_SUBJECT -> "academicstructure.manage_courses";
        };
        return permissionGate.allows(SecurityContextHolder.getContext().getAuthentication(), permission);
    }
}
