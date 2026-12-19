package com.red_escuela.backend.billing.run.operation;

import com.red_escuela.backend.billing.run.domain.BillingInvariantCheck;
import com.red_escuela.backend.billing.run.domain.BillingInvariantViolations;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class BillingInvariantReconciler {
    public static final String VIOLATIONS_METER = "billing.invariant.violations";
    public static final String CHECK_FAILURES_METER = "billing.invariant.check.failures";
    static final int DETAILS_LOGGED_PER_CHECK = 20;

    private static final Logger log = LoggerFactory.getLogger(BillingInvariantReconciler.class);

    private final BillingInvariantScanner scanner;
    private final MeterRegistry meterRegistry;
    private final Map<BillingInvariantCheck, AtomicInteger> violationsByCheck = new EnumMap<>(BillingInvariantCheck.class);

    public BillingInvariantReconciler(BillingInvariantScanner scanner, MeterRegistry meterRegistry) {
        this.scanner = scanner;
        this.meterRegistry = meterRegistry;
        BillingInvariantCheck.inPriorityOrder().forEach(check -> {
            AtomicInteger holder = new AtomicInteger();
            meterRegistry.gauge(VIOLATIONS_METER, Tags.of("invariant", check.metricCode()), holder);
            violationsByCheck.put(check, holder);
        });
    }

    public void reconcile() {
        BillingInvariantCheck.inPriorityOrder().forEach(this::reconcileOne);
    }

    private void reconcileOne(BillingInvariantCheck check) {
        try {
            BillingInvariantViolations violations = scanner.scan(check);
            violationsByCheck.get(check).set(violations.count());
            if (violations.count() > 0) {
                log.warn("Invariante de facturacion violada: invariante={}, casos={}{}, primeros={}", check.metricCode(), violations.count(),
                        violations.saturated() ? " o mas" : "", violations.details().stream().limit(DETAILS_LOGGED_PER_CHECK).toList());
            }
        } catch (RuntimeException failure) {
            meterRegistry.counter(CHECK_FAILURES_METER, "invariant", check.metricCode()).increment();
            log.error("No se pudo evaluar la invariante de facturacion {}", check.metricCode(), failure);
        }
    }
}
