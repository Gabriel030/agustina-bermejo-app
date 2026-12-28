package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMappingItem;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanMappingRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class PublishedPlanMappingFinder {

    private final CurriculumPlanMappingRepository mappingRepository;

    public PublishedPlanMappingFinder(CurriculumPlanMappingRepository mappingRepository) {
        this.mappingRepository = mappingRepository;
    }

    public List<PlanMappingItemView> findItems(Long fromPlanId, Long toPlanId) {
        return mappingRepository.findByFromPlanIdAndToPlanIdAndStatus(fromPlanId, toPlanId, PlanMappingStatus.PUBLISHED)
                .map(mapping -> mapping.getItems().stream().map(PublishedPlanMappingFinder::viewOf).toList())
                .orElseGet(List::of);
    }

    public Optional<Long> findPublishedMappingId(Long fromPlanId, Long toPlanId) {
        return mappingRepository.findByFromPlanIdAndToPlanIdAndStatus(fromPlanId, toPlanId, PlanMappingStatus.PUBLISHED)
                .map(CurriculumPlanMapping::getId);
    }

    public List<PublishedPlanMappingRef> findAllPublished() {
        return mappingRepository.findByStatusOrderByIdAsc(PlanMappingStatus.PUBLISHED).stream()
                .map(mapping -> new PublishedPlanMappingRef(mapping.getId(), mapping.getFromPlanId(), mapping.getToPlanId()))
                .toList();
    }

    private static PlanMappingItemView viewOf(CurriculumPlanMappingItem item) {
        return new PlanMappingItemView(item.getFromSubjectId(), item.getToSubjectId(), item.getKind(),
                item.getApprovalTransfer(), item.isCarryRegularity(), item.getMergeRule());
    }
}
