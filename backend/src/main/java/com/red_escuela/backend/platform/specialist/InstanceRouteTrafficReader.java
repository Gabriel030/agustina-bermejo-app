package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.domain.InstanceMetricsReport;
import com.red_escuela.backend.platform.domain.InstanceRoutesQuery;
import com.red_escuela.backend.platform.domain.InstanceRoutesView;
import com.red_escuela.backend.platform.domain.RouteTrafficTable;
import com.red_escuela.backend.platform.exception.InstituteNotFoundException;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository.RoutesSample;
import com.red_escuela.backend.platform.repository.PlatformInstituteRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

@Service
public class InstanceRouteTrafficReader {

    private final PlatformInstituteRepository instituteRepository;
    private final PlatformInstanceSampleRepository sampleRepository;
    private final Clock clock;
    private final int rawRetentionDays;

    public InstanceRouteTrafficReader(
            PlatformInstituteRepository instituteRepository,
            PlatformInstanceSampleRepository sampleRepository,
            Clock clock,
            @Value("${app.platform.panel.raw-retention-days:7}") int rawRetentionDays) {
        this.instituteRepository = instituteRepository;
        this.sampleRepository = sampleRepository;
        this.clock = clock;
        this.rawRetentionDays = rawRetentionDays;
    }

    @Transactional(readOnly = true)
    public InstanceRoutesView read(InstanceRoutesQuery query) {
        Long instituteId = query.instituteId();
        if (!instituteRepository.existsById(instituteId)) {
            throw new InstituteNotFoundException(instituteId);
        }
        LocalDateTime rawBoundary = LocalDateTime.now(clock).truncatedTo(ChronoUnit.HOURS).minusDays(rawRetentionDays);
        LocalDateTime effectiveFrom = query.from().isAfter(rawBoundary) ? query.from() : rawBoundary;
        List<List<InstanceMetricsReport.RouteTraffic>> reports = sampleRepository.findRoutesBetween(instituteId, effectiveFrom, query.to()).stream()
                .map(RoutesSample::getTopRoutes)
                .filter(Objects::nonNull)
                .toList();
        RouteTrafficTable table = RouteTrafficTable.of(reports, query.sort(), query.limit());
        return new InstanceRoutesView(effectiveFrom, query.to(), table);
    }
}
