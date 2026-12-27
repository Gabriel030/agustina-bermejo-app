package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceMetricsQuery;
import com.red_escuela.backend.platform.domain.MetricSeries;

public interface FindInstanceMetricsUseCase {

    MetricSeries findInstanceMetrics(InstanceMetricsQuery query);
}
