package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.HealthStatus;
import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.PlatformOverview;
import com.red_escuela.backend.platform.domain.PlatformOverview.AttentionItem;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class PlatformOverviewReader {

    private final PlatformInstituteRepository instituteRepository;
    private final InstituteHealthStatusReader statusReader;

    public PlatformOverviewReader(PlatformInstituteRepository instituteRepository, InstituteHealthStatusReader statusReader) {
        this.instituteRepository = instituteRepository;
        this.statusReader = statusReader;
    }

    @Transactional(readOnly = true)
    public PlatformOverview read(InstituteEnvironment environment) {
        List<PlatformInstitute> institutes = instituteRepository.findByEnvironment(environment, Sort.by("name"));
        Map<Long, HealthStatus> statuses = statusReader.statusesOf(institutes);
        Map<Long, LocalDateTime> lastReports = statusReader.lastReportTimesOf(institutes);
        List<AttentionItem> attention = institutes.stream()
                .filter(institute -> statuses.get(institute.getId()).state().needsAttention())
                .map(institute -> attentionItemOf(institute, statuses.get(institute.getId()), lastReports.get(institute.getId())))
                .sorted(Comparator.comparing((AttentionItem item) -> item.health().state().gaugeValue()).reversed().thenComparing(AttentionItem::name))
                .toList();
        return new PlatformOverview(environment, countsOf(statuses), attention);
    }

    private static AttentionItem attentionItemOf(PlatformInstitute institute, HealthStatus health, LocalDateTime lastReportAt) {
        return new AttentionItem(institute.getId(), institute.getName(), institute.getEnvironment(), institute.getHostLabel(), health, lastReportAt);
    }

    private static Map<HealthState, Long> countsOf(Map<Long, HealthStatus> statuses) {
        Map<HealthState, Long> counts = new EnumMap<>(HealthState.class);
        for (HealthState state : HealthState.values()) {
            counts.put(state, 0L);
        }
        statuses.values().forEach(status -> counts.merge(status.state(), 1L, Long::sum));
        return counts;
    }
}
