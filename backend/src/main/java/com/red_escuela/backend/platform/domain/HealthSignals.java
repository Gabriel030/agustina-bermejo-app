package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

record HealthSignals(HealthThresholds thresholds) {

    List<HealthSignal> of(HealthReadings readings, LocalDateTime now) {
        HealthReading latest = readings.latest();
        return Stream.of(
                        serverErrors(readings, latest),
                        latency(readings, latest),
                        clientErrors(latest),
                        hostCpu(readings),
                        memory(latest),
                        disk(latest),
                        heap(readings, latest),
                        pool(readings, latest),
                        dbConnections(latest),
                        longestQuery(latest),
                        backup(latest, now),
                        deadLetters(latest),
                        outbox(latest),
                        jobs(latest),
                        circuits(readings),
                        restarts(readings),
                        missing(readings, HealthArea.HOST, "CPU del host", reading -> reading.hostCpu() == null),
                        missing(readings, HealthArea.HOST, "memoria del host", reading -> reading.memoryAvailable() == null),
                        missing(readings, HealthArea.HOST, "disco del host", reading -> reading.diskFree() == null),
                        missing(readings, HealthArea.DATABASE, "pool de conexiones", reading -> reading.poolUsed() == null),
                        missing(readings, HealthArea.DATABASE, "conexiones de la base", reading -> reading.dbConnectionsUsed() == null))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<HealthSignal> serverErrors(HealthReadings readings, HealthReading latest) {
        if (latest.serverErrors() == null) {
            return Optional.empty();
        }
        HealthBand band = thresholds.serverErrorsPercent();
        Predicate<HealthReading> aboveCritical = reading -> reading.serverErrors() != null && reading.serverErrors().points().compareTo(band.critical()) > 0;
        HealthState level = band.whenAbove(latest.serverErrors().points());
        if (level == HealthState.CRITICAL && !readings.sustained(thresholds.shortSustain(), aboveCritical)) {
            level = HealthState.WARNING;
        }
        return signal(HealthArea.APPLICATION, level, "Errores de servidor: " + percentText(latest.serverErrors()) + " de los pedidos");
    }

    private Optional<HealthSignal> latency(HealthReadings readings, HealthReading latest) {
        if (latest.p95Ms() == null) {
            return Optional.empty();
        }
        HealthBand band = thresholds.latencyP95Ms();
        Predicate<HealthReading> aboveCritical = reading -> reading.p95Ms() != null && BigDecimal.valueOf(reading.p95Ms()).compareTo(band.critical()) > 0;
        HealthState level = band.whenAbove(BigDecimal.valueOf(latest.p95Ms()));
        if (level == HealthState.CRITICAL && !readings.sustained(thresholds.longSustain(), aboveCritical)) {
            level = HealthState.WARNING;
        }
        return signal(HealthArea.APPLICATION, level, "Latencia p95 de " + latest.p95Ms() + " ms");
    }

    private Optional<HealthSignal> clientErrors(HealthReading latest) {
        if (latest.clientErrors() == null || latest.requestsPerSecond() == null) {
            return Optional.empty();
        }
        boolean enoughTraffic = latest.requestsPerSecond().compareTo(thresholds.clientErrorsMinRequestsPerSecond()) > 0;
        boolean aboveLimit = latest.clientErrors().points().compareTo(thresholds.clientErrorsWarningPercent()) > 0;
        if (!enoughTraffic || !aboveLimit) {
            return Optional.empty();
        }
        return signal(HealthArea.APPLICATION, HealthState.WARNING, "Errores 4xx: " + percentText(latest.clientErrors()) + " de los pedidos (informativo)");
    }

    private Optional<HealthSignal> hostCpu(HealthReadings readings) {
        Optional<BigDecimal> average = readings.averagePointsWithin(thresholds.cpuAverageWindow(), HealthReading::hostCpu);
        return average.flatMap(points -> signal(HealthArea.HOST, thresholds.hostCpuPercent().whenAbove(points), "CPU del host en " + decimalText(points) + " % promedio"));
    }

    private Optional<HealthSignal> memory(HealthReading latest) {
        if (latest.memoryAvailable() == null) {
            return Optional.empty();
        }
        HealthState level = thresholds.memoryAvailablePercent().whenBelow(latest.memoryAvailable().points());
        return signal(HealthArea.HOST, level, "Memoria disponible del host: " + percentText(latest.memoryAvailable()));
    }

    private Optional<HealthSignal> disk(HealthReading latest) {
        if (latest.diskFree() == null) {
            return Optional.empty();
        }
        HealthState level = thresholds.diskFreePercent().whenBelow(latest.diskFree().points());
        return signal(HealthArea.HOST, level, "Disco libre: " + percentText(latest.diskFree()));
    }

    private Optional<HealthSignal> heap(HealthReadings readings, HealthReading latest) {
        if (latest.heapUsed() == null) {
            return Optional.empty();
        }
        HealthBand band = thresholds.heapPercent();
        HealthState level = sustainedLevel(readings, HealthReading::heapUsed, band);
        return signal(HealthArea.APPLICATION, level, "Memoria de la aplicación en " + percentText(latest.heapUsed()));
    }

    private HealthState sustainedLevel(HealthReadings readings, Function<HealthReading, Percentage> measure, HealthBand band) {
        if (readings.sustained(thresholds.shortSustain(), reading -> isAbove(measure.apply(reading), band.critical()))) {
            return HealthState.CRITICAL;
        }
        if (readings.sustained(thresholds.longSustain(), reading -> isAbove(measure.apply(reading), band.warning()))) {
            return HealthState.WARNING;
        }
        return HealthState.OK;
    }

    private static boolean isAbove(Percentage percentage, BigDecimal limit) {
        return percentage != null && percentage.points().compareTo(limit) > 0;
    }

    private Optional<HealthSignal> pool(HealthReadings readings, HealthReading latest) {
        if (latest.poolUsed() == null) {
            return Optional.empty();
        }
        HealthBand band = thresholds.poolPercent();
        Predicate<HealthReading> saturated = reading -> reading.poolUsed() != null && band.criticalIsReachedBy(reading.poolUsed().points())
                || reading.poolPending() != null && reading.poolPending() > 0;
        HealthState level = band.whenAtLeast(latest.poolUsed().points());
        if (level == HealthState.CRITICAL && !readings.sustained(thresholds.shortSustain(), saturated)) {
            level = HealthState.WARNING;
        }
        return signal(HealthArea.DATABASE, level, "Pool de conexiones al " + percentText(latest.poolUsed()));
    }

    private Optional<HealthSignal> dbConnections(HealthReading latest) {
        if (latest.dbConnectionsUsed() == null) {
            return Optional.empty();
        }
        HealthState level = thresholds.dbConnectionsPercent().whenAbove(latest.dbConnectionsUsed().points());
        return signal(HealthArea.DATABASE, level, "Conexiones de la base al " + percentText(latest.dbConnectionsUsed()));
    }

    private Optional<HealthSignal> longestQuery(HealthReading latest) {
        if (latest.longestQueryMs() == null) {
            return Optional.empty();
        }
        HealthState level = thresholds.longestQueryMs().whenAbove(BigDecimal.valueOf(latest.longestQueryMs()));
        return signal(HealthArea.DATABASE, level, "Consulta activa de " + latest.longestQueryMs() / 1000 + " s");
    }

    private Optional<HealthSignal> backup(HealthReading latest, LocalDateTime now) {
        LocalDateTime lastSuccessAt = latest.backupLastSuccessAt();
        if (lastSuccessAt != null && Duration.between(lastSuccessAt, now).compareTo(thresholds.backupMaxAge()) > 0) {
            return signal(HealthArea.BACKUP, HealthState.CRITICAL, "Último backup exitoso hace más de " + thresholds.backupMaxAge().toHours() + " h");
        }
        if (Boolean.FALSE.equals(latest.backupLastRunOk())) {
            return signal(HealthArea.BACKUP, HealthState.WARNING, "La última corrida del backup falló");
        }
        return Optional.empty();
    }

    private Optional<HealthSignal> deadLetters(HealthReading latest) {
        if (latest.deadLetters() == null || latest.deadLetters() <= 0) {
            return Optional.empty();
        }
        return signal(HealthArea.APPLICATION, HealthState.CRITICAL, latest.deadLetters() + " eventos en dead-letter");
    }

    private Optional<HealthSignal> outbox(HealthReading latest) {
        if (latest.outboxOldestSeconds() == null) {
            return Optional.empty();
        }
        HealthState level = thresholds.outboxOldestSeconds().whenAbove(BigDecimal.valueOf(latest.outboxOldestSeconds()));
        return signal(HealthArea.APPLICATION, level, "Publicación de eventos demorada " + latest.outboxOldestSeconds() / 60 + " min");
    }

    private Optional<HealthSignal> jobs(HealthReading latest) {
        if (latest.jobsStaleCritical() != null && latest.jobsStaleCritical() > 0) {
            return signal(HealthArea.APPLICATION, HealthState.CRITICAL, latest.jobsStaleCritical() + " tareas críticas atrasadas");
        }
        if (latest.jobsStale() != null && latest.jobsStale() > 0) {
            return signal(HealthArea.APPLICATION, HealthState.WARNING, latest.jobsStale() + " tareas atrasadas");
        }
        return Optional.empty();
    }

    private Optional<HealthSignal> circuits(HealthReadings readings) {
        boolean open = readings.sustained(thresholds.circuitOpenFor(), reading -> reading.circuitsOpen() != null && reading.circuitsOpen() > 0);
        if (!open) {
            return Optional.empty();
        }
        return signal(HealthArea.APPLICATION, HealthState.WARNING, "Circuit breakers abiertos hace más de " + thresholds.circuitOpenFor().toMinutes() + " min");
    }

    private Optional<HealthSignal> restarts(HealthReadings readings) {
        int restarts = readings.restartsWithin(thresholds.restartsWindow());
        HealthState level = thresholds.restartsPerHour().whenAtLeast(BigDecimal.valueOf(restarts));
        return signal(HealthArea.APPLICATION, level, restarts + " reinicios en la última hora");
    }

    private Optional<HealthSignal> missing(HealthReadings readings, HealthArea area, String label, Predicate<HealthReading> lacks) {
        if (!lacks.test(readings.latest())) {
            return Optional.empty();
        }
        String reason = "Sin dato de " + label;
        if (readings.lackingInTheLast(thresholds.missingDataReports(), lacks)) {
            return Optional.of(HealthSignal.of(area, HealthState.WARNING, reason));
        }
        return Optional.of(HealthSignal.informative(area, reason));
    }

    private static Optional<HealthSignal> signal(HealthArea area, HealthState level, String reason) {
        if (level == HealthState.OK) {
            return Optional.empty();
        }
        return Optional.of(HealthSignal.of(area, level, reason));
    }

    private static String percentText(Percentage percentage) {
        return decimalText(percentage.points()) + " %";
    }

    private static String decimalText(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
