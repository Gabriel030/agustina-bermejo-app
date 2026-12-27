package com.red_escuela.backend.platform.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

public enum MetricAggregation {
    SUM {
        @Override
        Optional<BigDecimal> combine(List<WeightedValue> values) {
            return values.stream().map(WeightedValue::value).reduce(BigDecimal::add);
        }
    },
    MAX {
        @Override
        Optional<BigDecimal> combine(List<WeightedValue> values) {
            return values.stream().map(WeightedValue::value).reduce(BigDecimal::max);
        }
    },
    AVERAGE {
        @Override
        Optional<BigDecimal> combine(List<WeightedValue> values) {
            BigDecimal totalWeight = values.stream().map(WeightedValue::weight).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (totalWeight.signum() == 0) {
                return Optional.empty();
            }
            BigDecimal weighted = values.stream().map(WeightedValue::weighted).reduce(BigDecimal.ZERO, BigDecimal::add);
            return Optional.of(weighted.divide(totalWeight, 2, RoundingMode.HALF_UP));
        }
    };

    abstract Optional<BigDecimal> combine(List<WeightedValue> values);

    record WeightedValue(BigDecimal value, int sampleCount) {

        BigDecimal weight() {
            return BigDecimal.valueOf(sampleCount);
        }

        BigDecimal weighted() {
            return value.multiply(weight());
        }
    }
}
