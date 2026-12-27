package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceMetricsQuery;
import com.red_escuela.backend.platform.domain.MetricSeries;
import com.red_escuela.backend.platform.specialist.InstanceMetricSeriesReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FindInstanceMetricsService implements FindInstanceMetricsUseCase {

    private final InstanceMetricSeriesReader seriesReader;

    public FindInstanceMetricsService(InstanceMetricSeriesReader seriesReader) {
        this.seriesReader = seriesReader;
    }

    @Override
    public MetricSeries findInstanceMetrics(InstanceMetricsQuery query) {
        return seriesReader.read(query);
    }
}
