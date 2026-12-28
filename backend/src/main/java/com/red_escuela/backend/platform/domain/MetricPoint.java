package com.red_escuela.backend.platform.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record MetricPoint(LocalDateTime at, BigDecimal value) {
}
