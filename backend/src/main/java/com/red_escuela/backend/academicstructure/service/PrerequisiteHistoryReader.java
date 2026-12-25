package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteHistoryEntryResponse;
import com.red_escuela.backend.academicstructure.entity.PrerequisiteHistoryEntry;
import com.red_escuela.backend.academicstructure.exception.ProgramSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.PrerequisiteHistoryRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.pagination.PageResponse;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PrerequisiteHistoryReader {

    private final PrerequisiteHistoryRepository historyRepository;
    private final CurriculumPlanRepository planRepository;
    private final ProgramSubjectRepository programSubjectRepository;
    private final PersonNameFinder personNameFinder;

    public PrerequisiteHistoryReader(PrerequisiteHistoryRepository historyRepository,
                                     CurriculumPlanRepository planRepository,
                                     ProgramSubjectRepository programSubjectRepository,
                                     PersonNameFinder personNameFinder) {
        this.historyRepository = historyRepository;
        this.planRepository = planRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.personNameFinder = personNameFinder;
    }

    public PageResponse<PrerequisiteHistoryEntryResponse> listByPlan(Long planId, int page, int size) {
        if (!planRepository.existsById(planId)) {
            throw new CurriculumPlanNotFoundException(planId);
        }
        return pageOf(historyRepository.findByPlanIdOrderByOccurredAtDescIdDesc(planId), page, size);
    }

    public PageResponse<PrerequisiteHistoryEntryResponse> listByProgramSubject(Long programSubjectId, int page, int size) {
        if (!programSubjectRepository.existsById(programSubjectId)) {
            throw new ProgramSubjectNotFoundException(programSubjectId);
        }
        return pageOf(historyRepository.findByProgramSubjectInvolved(programSubjectId), page, size);
    }

    private static String actorNameOf(Map<Long, String> actorNames, PrerequisiteHistoryEntry entry) {
        return entry.getActorPersonId() == null ? null : actorNames.get(entry.getActorPersonId());
    }

    private PageResponse<PrerequisiteHistoryEntryResponse> pageOf(List<PrerequisiteHistoryEntry> entries, int page, int size) {
        Set<Long> actorIds = entries.stream().map(PrerequisiteHistoryEntry::getActorPersonId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> actorNames = personNameFinder.findFullNamesByPersonId(actorIds);
        List<PrerequisiteHistoryEntryResponse> responses = entries.stream()
                .map(entry -> PrerequisiteHistoryEntryResponse.from(entry, actorNameOf(actorNames, entry)))
                .toList();
        return PageResponse.of(responses, page, size);
    }
}
