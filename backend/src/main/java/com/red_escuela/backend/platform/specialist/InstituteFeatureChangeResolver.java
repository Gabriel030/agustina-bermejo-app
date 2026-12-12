package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.DesiredFeatureChange;
import com.red_escuela.backend.platform.domain.FeatureChangeOutcome;
import com.red_escuela.backend.platform.domain.InstituteFeatureChangeStatus;
import com.red_escuela.backend.platform.domain.ReportedModule;
import com.red_escuela.backend.platform.entity.PlatformInstituteFeatureChange;
import com.red_escuela.backend.platform.repository.PlatformInstituteFeatureChangeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InstituteFeatureChangeResolver {

    private final PlatformInstituteFeatureChangeRepository changeRepository;

    public InstituteFeatureChangeResolver(PlatformInstituteFeatureChangeRepository changeRepository) {
        this.changeRepository = changeRepository;
    }

    @Transactional
    public void resolve(Long instituteId, List<ReportedModule> reportedModules, List<FeatureChangeOutcome> outcomes, LocalDateTime now) {
        Map<String, ReportedModule> reportedByCode = reportedModules.stream()
                .collect(Collectors.toMap(ReportedModule::code, Function.identity(), (first, second) -> second));
        Map<Long, FeatureChangeOutcome> outcomesById = outcomes.stream()
                .collect(Collectors.toMap(FeatureChangeOutcome::changeId, Function.identity(), (first, second) -> second));
        for (PlatformInstituteFeatureChange change : changeRepository.findByInstituteIdAndStatusOrderByIdAsc(instituteId, InstituteFeatureChangeStatus.PENDING)) {
            FeatureChangeOutcome outcome = outcomesById.get(change.getId());
            ReportedModule reported = reportedByCode.get(change.getCode());
            if (outcome != null && !outcome.applied()) {
                change.markRejected(now, outcome.rejectionCode());
            } else if (outcome != null || (reported != null && reported.enabled() == change.isEnabled())) {
                change.markApplied(now);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<DesiredFeatureChange> desiredFor(Long instituteId) {
        return changeRepository.findByInstituteIdAndStatusOrderByIdAsc(instituteId, InstituteFeatureChangeStatus.PENDING).stream()
                .map(change -> new DesiredFeatureChange(change.getId(), change.getCode(), change.isEnabled(), change.getReason()))
                .toList();
    }
}
