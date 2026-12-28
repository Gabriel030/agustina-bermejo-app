package com.red_escuela.backend.feedback.specialist;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackFilter;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackInstitutes;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackSort;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackRepository;
import com.red_escuela.backend.feedback.repository.PlatformFeedbackSpecifications;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Set;

@Component
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformFeedbackFinder {

    private final PlatformFeedbackRepository platformFeedbackRepository;
    private final Clock clock;

    public PlatformFeedbackFinder(PlatformFeedbackRepository platformFeedbackRepository, Clock clock) {
        this.platformFeedbackRepository = platformFeedbackRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<PlatformFeedback> findPage(PlatformFeedbackFilter filter, PlatformFeedbackInstitutes institutes, PlatformFeedbackSort sort, int page, int size) {
        Sort.Direction direction = sort.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort order = Sort.by(direction, sort.property()).and(Sort.by(Sort.Direction.ASC, "id"));
        return platformFeedbackRepository.findAll(specificationOf(filter, institutes), PageRequest.of(page, size, order));
    }

    @Transactional(readOnly = true)
    public long countMatching(PlatformFeedbackFilter filter, PlatformFeedbackInstitutes institutes) {
        return platformFeedbackRepository.count(specificationOf(filter, institutes));
    }

    private Specification<PlatformFeedback> specificationOf(PlatformFeedbackFilter filter, PlatformFeedbackInstitutes institutes) {
        Specification<PlatformFeedback> specification = PlatformFeedbackSpecifications.matching(filter, clock.getZone());
        if (filter.environment() == null || filter.environment().isBlank()) {
            return specification;
        }
        Set<Long> instituteIdsInEnvironment = institutes.idsInEnvironment(filter.environment());
        return specification.and(PlatformFeedbackSpecifications.withInstituteIn(instituteIdsInEnvironment));
    }
}
