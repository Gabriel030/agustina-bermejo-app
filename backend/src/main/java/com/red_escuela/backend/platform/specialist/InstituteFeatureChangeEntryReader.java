package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.ActorSummary;
import com.red_escuela.backend.platform.domain.InstituteFeatureChangeEntry;
import com.red_escuela.backend.platform.entity.PlatformInstituteFeatureChange;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstituteFeatureChangeRepository;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class InstituteFeatureChangeEntryReader {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Order.desc("requestedAt"), Sort.Order.desc("id"));

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstituteFeatureChangeRepository changeRepository;
    private final ActorSummaryFinder actorSummaryFinder;

    public InstituteFeatureChangeEntryReader(
            PlatformInstituteRepository instituteRepository,
            PlatformInstituteFeatureChangeRepository changeRepository,
            ActorSummaryFinder actorSummaryFinder) {
        this.instituteRepository = instituteRepository;
        this.changeRepository = changeRepository;
        this.actorSummaryFinder = actorSummaryFinder;
    }

    @Transactional(readOnly = true)
    public Page<InstituteFeatureChangeEntry> readHistory(Long instituteId, Pageable pageable) {
        if (!instituteRepository.existsById(instituteId)) {
            throw new InstituteNotFoundException(instituteId);
        }
        Page<PlatformInstituteFeatureChange> page = changeRepository.findByInstituteId(
                instituteId, PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), NEWEST_FIRST));
        Map<Long, ActorSummary> actors = actorSummaryFinder.findAll(page.getContent().stream().map(PlatformInstituteFeatureChange::getRequestedById).toList());
        return page.map(change -> entryOf(change, actors));
    }

    public InstituteFeatureChangeEntry read(PlatformInstituteFeatureChange change) {
        return entryOf(change, actorSummaryFinder.findAll(List.of(change.getRequestedById())));
    }

    private static InstituteFeatureChangeEntry entryOf(PlatformInstituteFeatureChange change, Map<Long, ActorSummary> actors) {
        return new InstituteFeatureChangeEntry(
                change.getId(), change.getCode(), change.isEnabled(), change.getReason(), actors.get(change.getRequestedById()),
                change.getRequestedAt(), change.getStatus(), change.getResolvedAt(), change.getRejectionCode());
    }
}
