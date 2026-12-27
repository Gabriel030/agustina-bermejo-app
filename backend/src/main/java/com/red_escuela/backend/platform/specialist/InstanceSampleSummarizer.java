package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.platform.repository.PlatformInstanceSampleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Component
public class InstanceSampleSummarizer {

    private final PlatformInstanceSampleRepository sampleRepository;
    private final int rawRetentionDays;
    private final int hourlyRetentionMonths;

    public InstanceSampleSummarizer(
            PlatformInstanceSampleRepository sampleRepository,
            @Value("${app.platform.panel.raw-retention-days:7}") int rawRetentionDays,
            @Value("${app.platform.panel.hourly-retention-months:13}") int hourlyRetentionMonths) {
        this.sampleRepository = sampleRepository;
        this.rawRetentionDays = rawRetentionDays;
        this.hourlyRetentionMonths = hourlyRetentionMonths;
    }

    @Transactional
    public void summarize(LocalDateTime now) {
        LocalDateTime openHourStart = now.truncatedTo(ChronoUnit.HOURS);
        sampleRepository.summarizeHoursBefore(openHourStart);
        sampleRepository.deleteSampledBefore(openHourStart.minusDays(rawRetentionDays));
        sampleRepository.deleteHourlyBefore(openHourStart.minusMonths(hourlyRetentionMonths));
    }
}
