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
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SyllabusReader {

    private final SyllabusRepository syllabusRepository;
    private final SyllabusHolderDirectory holderDirectory;

    public SyllabusReader(SyllabusRepository syllabusRepository, SyllabusHolderDirectory holderDirectory) {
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
        boolean owner = syllabus.isOwnedBy(reference.kind(), reference.id());
        SyllabusVersion version = syllabus.version(versionNumber)
                .filter(candidate -> owner || candidate.isPublished())
                .orElseThrow(() -> new SyllabusVersionNotFoundException(syllabus.getId(), versionNumber));
        return SyllabusVersionResponse.from(version);
    }

    @Transactional(readOnly = true)
    public Optional<SyllabusVersionResponse> currentVersionOf(Long syllabusId) {
        if (syllabusId == null) {
            return Optional.empty();
        }
        return syllabusRepository.findById(syllabusId).flatMap(Syllabus::currentVersion)
                .map(SyllabusVersionResponse::from);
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
        SyllabusVersionResponse draft = owner ? syllabus.draft().map(SyllabusVersionResponse::from).orElse(null) : null;
        List<SyllabusVersionSummaryResponse> versions = syllabus.getVersions().stream()
                .filter(version -> owner || version.isPublished()).map(SyllabusVersionSummaryResponse::from).toList();
        return new SyllabusViewResponse(syllabus.getId(), relation.name(), origin, sharedByCount, current, draft, versions);
    }
}
