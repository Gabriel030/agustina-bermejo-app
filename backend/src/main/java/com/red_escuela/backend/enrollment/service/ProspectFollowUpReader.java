package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProspectFollowUpResponse;
import com.red_escuela.backend.enrollment.dto.ProspectListFilter;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectStage;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProspectFollowUpReader {

    private static final Long INITIAL_VERSION = 0L;

    private final ProspectFollowUpRepository followUpRepository;
    private final PersonNameFinder personNameFinder;
    private final ProspectInterestFinder interestFinder;

    public ProspectFollowUpReader(ProspectFollowUpRepository followUpRepository, PersonNameFinder personNameFinder,
                                  ProspectInterestFinder interestFinder) {
        this.interestFinder = interestFinder;
        this.followUpRepository = followUpRepository;
        this.personNameFinder = personNameFinder;
    }

    public ProspectFollowUpResponse find(Long studentId) {
        return findByStudentIds(List.of(studentId)).get(studentId);
    }

    public Map<Long, ProspectFollowUpResponse> findByStudentIds(Collection<Long> studentIds) {
        Map<Long, ProspectFollowUp> stored = followUpRepository.findByStudentIdIn(studentIds).stream()
                .collect(Collectors.toMap(ProspectFollowUp::getStudentId, followUp -> followUp));
        Set<Long> assigneeIds = stored.values().stream().map(ProspectFollowUp::getAssignedPersonId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> assigneeNames = personNameFinder.findFullNamesByPersonId(assigneeIds);
        Map<Long, ProspectInterest> interests = interestFinder.findByStudentIds(studentIds);
        Map<Long, ProspectFollowUpResponse> responses = new HashMap<>();
        for (Long studentId : new HashSet<>(studentIds)) {
            ProspectFollowUp followUp = stored.get(studentId);
            ProspectFollowUpResponse response = followUp == null
                    ? new ProspectFollowUpResponse(studentId, ProspectStage.NEW, null, null, null, null, INITIAL_VERSION, null, null, null)
                    : ProspectFollowUpResponse.from(followUp, assigneeNameOf(followUp, assigneeNames));
            ProspectInterest interest = interests.get(studentId);
            responses.put(studentId, interest == null ? response : response.withInterest(interest.programId(), interest.programCohortId()));
        }
        return responses;
    }

    private static String assigneeNameOf(ProspectFollowUp followUp, Map<Long, String> assigneeNames) {
        return Optional.ofNullable(followUp.getAssignedPersonId()).map(assigneeNames::get).orElse(null);
    }

    public boolean isKeptAfterConfirmation(Long studentId) {
        return followUpRepository.existsByStudentIdAndStageIn(studentId, ProspectStage.KEPT_AFTER_CONFIRMATION);
    }

    public List<Long> findStudentIdsKeptAfterConfirmation() {
        return followUpRepository.findStudentIdsByStageIn(ProspectStage.KEPT_AFTER_CONFIRMATION);
    }

    public Optional<Set<Long>> findStudentIdsMatching(ProspectListFilter filter) {
        if (filter.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new HashSet<>(followUpRepository.findStudentIdsMatching(filter.stage(), filter.source(),
                filter.assignedPersonId())));
    }
}
