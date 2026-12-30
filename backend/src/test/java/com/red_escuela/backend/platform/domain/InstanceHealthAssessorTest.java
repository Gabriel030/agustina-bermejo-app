package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import static org.assertj.core.api.Assertions.assertThat;

class InstanceHealthAssessorTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 27, 12, 0, 0);
    private static final LocalDateTime LAST_SEEN = NOW.minusSeconds(30);

    private final InstanceHealthAssessor assessor = new InstanceHealthAssessor(HealthThresholds.defaults());

    private static Percentage points(double value) {
        return Percentage.ofPoints(BigDecimal.valueOf(value));
    }

    private static HealthReading.HealthReadingBuilder healthyAt(LocalDateTime sampledAt) {
        return HealthReading.builder()
                .sampledAt(sampledAt)
                .windowSeconds(60)
                .hostCpu(points(20))
                .memoryAvailable(points(60))
                .diskFree(points(70))
                .heapUsed(points(40))
                .poolUsed(points(10))
                .poolPending(0)
                .dbConnectionsUsed(points(10))
                .serverErrors(points(0))
                .clientErrors(points(1))
                .requestsPerSecond(BigDecimal.ONE)
                .longestQueryMs(100L)
                .backupLastSuccessAt(NOW.minusHours(2))
                .backupLastRunOk(true)
                .outboxOldestSeconds(0L)
                .deadLetters(0)
                .jobsStale(0)
                .jobsStaleCritical(0)
                .circuitsOpen(0)
                .processUptimeSeconds(10_000L);
    }

    private static HealthReadings single(UnaryOperator<HealthReading.HealthReadingBuilder> change) {
        HealthReading reading = change.apply(healthyAt(NOW.minusSeconds(30))).build();
        return new HealthReadings(List.of(reading));
    }

    private static HealthReadings history(int minutes, UnaryOperator<HealthReading.HealthReadingBuilder> change) {
        List<HealthReading> readings = new ArrayList<>();
        for (int minute = 0; minute <= minutes; minute++) {
            readings.add(change.apply(healthyAt(NOW.minusSeconds(30).minusMinutes(minute))).build());
        }
        return new HealthReadings(readings);
    }

    private HealthAssessment assess(HealthReadings readings) {
        return assessor.assess(LAST_SEEN, 60, readings, NOW);
    }

    @Test
    void neverSeenInstanceIsNever() {
        HealthAssessment assessment = assessor.assess(null, null, HealthReadings.none(), NOW);

        assertThat(assessment.state()).isEqualTo(HealthState.NEVER);
        assertThat(assessment.reasons()).isEmpty();
    }

    @Test
    void silenceLongerThanThreeIntervalsIsStale() {
        HealthAssessment assessment = assessor.assess(NOW.minusMinutes(4), 60, single(builder -> builder), NOW);

        assertThat(assessment.state()).isEqualTo(HealthState.STALE);
        assertThat(assessment.reasons()).containsExactly("Sin reporte hace 4 min");
    }

    @Test
    void silenceWithinThreeIntervalsKeepsTheMetricsState() {
        HealthAssessment assessment = assessor.assess(NOW.minusMinutes(2), 60, single(builder -> builder), NOW);

        assertThat(assessment.state()).isEqualTo(HealthState.OK);
    }

    @Test
    void silenceLongerThanFifteenMinutesIsOfflineEvenWithOldCriticalMetrics() {
        HealthAssessment assessment = assessor.assess(NOW.minusMinutes(16), 60, single(builder -> builder.deadLetters(3)), NOW);

        assertThat(assessment.state()).isEqualTo(HealthState.OFFLINE);
        assertThat(assessment.reasons()).containsExactly("Sin reporte hace 16 min");
    }

    @Test
    void undeclaredIntervalUsesTheDefaultOne() {
        HealthAssessment assessment = assessor.assess(NOW.minusMinutes(4), null, single(builder -> builder), NOW);

        assertThat(assessment.state()).isEqualTo(HealthState.STALE);
    }

    @Test
    void contactWithoutMetricsIsOkWithAnExplanation() {
        HealthAssessment assessment = assess(HealthReadings.none());

        assertThat(assessment.state()).isEqualTo(HealthState.OK);
        assertThat(assessment.reasons()).containsExactly("Versión sin reporte de métricas");
    }

    @Test
    void healthyReadingIsOkWithoutReasons() {
        HealthAssessment assessment = assess(single(builder -> builder));

        assertThat(assessment.state()).isEqualTo(HealthState.OK);
        assertThat(assessment.reasons()).isEmpty();
    }

    @Test
    void serverErrorsAboveOnePercentAreWarning() {
        HealthAssessment assessment = assess(single(builder -> builder.serverErrors(points(1.5))));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
        assertThat(assessment.reasons()).containsExactly("Errores de servidor: 1,5 % de los pedidos");
    }

    @Test
    void serverErrorsAboveFivePercentInASingleReportAreOnlyWarning() {
        HealthAssessment assessment = assess(single(builder -> builder.serverErrors(points(6))));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
    }

    @Test
    void serverErrorsAboveFivePercentForFiveMinutesAreCritical() {
        HealthAssessment assessment = assess(history(5, builder -> builder.serverErrors(points(6))));

        assertThat(assessment.state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void serverErrorsAboveFivePercentForLessThanFiveMinutesAreNotCritical() {
        HealthAssessment assessment = assess(history(3, builder -> builder.serverErrors(points(6))));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
    }

    @Test
    void latencyAboveOneSecondIsWarningAndAboveTwoSecondsForTenMinutesIsCritical() {
        assertThat(assess(single(builder -> builder.p95Ms(1500))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.p95Ms(2500))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(history(10, builder -> builder.p95Ms(2500))).state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void missingLatencyDoesNotCountAsMissingData() {
        HealthAssessment assessment = assess(single(builder -> builder.p95Ms(null)));

        assertThat(assessment.state()).isEqualTo(HealthState.OK);
        assertThat(assessment.reasons()).isEmpty();
    }

    @Test
    void clientErrorsAboveTwentyFivePercentWithTrafficAreWarning() {
        HealthAssessment assessment = assess(single(builder -> builder.clientErrors(points(30)).requestsPerSecond(BigDecimal.ONE)));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
        assertThat(assessment.reasons()).containsExactly("Errores 4xx: 30 % de los pedidos (informativo)");
    }

    @Test
    void clientErrorsWithoutEnoughTrafficAreIgnored() {
        HealthAssessment assessment = assess(single(builder -> builder.clientErrors(points(30)).requestsPerSecond(new BigDecimal("0.05"))));

        assertThat(assessment.state()).isEqualTo(HealthState.OK);
    }

    @Test
    void hostCpuIsAveragedOverTenMinutes() {
        List<HealthReading> readings = new ArrayList<>();
        for (int minute = 0; minute <= 9; minute++) {
            double cpu = minute < 5 ? 100 : 70;
            readings.add(healthyAt(NOW.minusSeconds(30).minusMinutes(minute)).hostCpu(points(cpu)).build());
        }

        HealthAssessment assessment = assess(new HealthReadings(readings));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
        assertThat(assessment.reasons()).containsExactly("CPU del host en 85 % promedio");
    }

    @Test
    void hostCpuAveragingAboveNinetyFivePercentIsCritical() {
        HealthAssessment assessment = assess(history(9, builder -> builder.hostCpu(points(97))));

        assertThat(assessment.state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void memoryAvailableBelowFifteenPercentIsWarningAndBelowSevenIsCritical() {
        assertThat(assess(single(builder -> builder.memoryAvailable(points(14)))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.memoryAvailable(points(6)))).state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assess(single(builder -> builder.memoryAvailable(points(15)))).state()).isEqualTo(HealthState.OK);
    }

    @Test
    void diskFreeBelowTwentyFivePercentIsWarningAndBelowFifteenIsCritical() {
        assertThat(assess(single(builder -> builder.diskFree(points(24)))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.diskFree(points(14)))).state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assess(single(builder -> builder.diskFree(points(25)))).state()).isEqualTo(HealthState.OK);
    }

    @Test
    void heapAboveEightyFivePercentForTenMinutesIsWarningAndAboveNinetyFiveForFiveIsCritical() {
        assertThat(assess(single(builder -> builder.heapUsed(points(90)))).state()).isEqualTo(HealthState.OK);
        assertThat(assess(history(10, builder -> builder.heapUsed(points(90)))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(history(5, builder -> builder.heapUsed(points(97)))).state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void poolAtEightyPercentIsWarningAndSaturatedForFiveMinutesIsCritical() {
        assertThat(assess(single(builder -> builder.poolUsed(points(80)))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.poolUsed(points(95)))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(history(5, builder -> builder.poolUsed(points(95)))).state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void pendingConnectionsSustainedMakeThePoolCriticalOnceItIsBusy() {
        HealthAssessment assessment = assess(history(5, builder -> builder.poolUsed(points(92)).poolPending(2)));

        assertThat(assessment.state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void databaseConnectionsAboveEightyPercentAreWarningAndAboveNinetyFiveCritical() {
        assertThat(assess(single(builder -> builder.dbConnectionsUsed(points(85)))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.dbConnectionsUsed(points(96)))).state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void longestQueryAboveThirtySecondsIsWarningAndAboveSixtyCritical() {
        assertThat(assess(single(builder -> builder.longestQueryMs(31_000L))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.longestQueryMs(61_000L))).state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assess(single(builder -> builder.longestQueryMs(30_000L))).state()).isEqualTo(HealthState.OK);
    }

    @Test
    void backupOlderThanThirteenHoursIsCritical() {
        HealthAssessment assessment = assess(single(builder -> builder.backupLastSuccessAt(NOW.minusHours(14))));

        assertThat(assessment.state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assessment.reasons()).containsExactly("Último backup exitoso hace más de 13 h");
    }

    @Test
    void failedBackupRunWithARecentSuccessIsWarning() {
        HealthAssessment assessment = assess(single(builder -> builder.backupLastRunOk(false)));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
    }

    @Test
    void deadLettersAreCritical() {
        HealthAssessment assessment = assess(single(builder -> builder.deadLetters(2)));

        assertThat(assessment.state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assessment.reasons()).containsExactly("2 eventos en dead-letter");
    }

    @Test
    void outboxDelayedMoreThanFifteenMinutesIsWarningAndMoreThanOneHourCritical() {
        assertThat(assess(single(builder -> builder.outboxOldestSeconds(1000L))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.outboxOldestSeconds(3601L))).state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assess(single(builder -> builder.outboxOldestSeconds(900L))).state()).isEqualTo(HealthState.OK);
    }

    @Test
    void staleJobsAreWarningAndCriticalStaleJobsAreCritical() {
        assertThat(assess(single(builder -> builder.jobsStale(1))).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(single(builder -> builder.jobsStale(1).jobsStaleCritical(1))).state()).isEqualTo(HealthState.CRITICAL);
    }

    @Test
    void circuitsOpenForFifteenMinutesAreWarning() {
        assertThat(assess(single(builder -> builder.circuitsOpen(1))).state()).isEqualTo(HealthState.OK);
        assertThat(assess(history(15, builder -> builder.circuitsOpen(1))).state()).isEqualTo(HealthState.WARNING);
    }

    @Test
    void twoRestartsInAnHourAreWarningAndFourAreCritical() {
        assertThat(assess(restarts(2)).state()).isEqualTo(HealthState.WARNING);
        assertThat(assess(restarts(4)).state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assess(restarts(1)).state()).isEqualTo(HealthState.OK);
    }

    private static HealthReadings restarts(int count) {
        long[] uptimes = new long[11];
        uptimes[10] = 10_000L;
        for (int minute = 9; minute >= 0; minute--) {
            boolean restartHere = minute % 2 == 1 && minute <= count * 2 - 1;
            uptimes[minute] = restartHere ? 30L : uptimes[minute + 1] + 60L;
        }
        List<HealthReading> readings = new ArrayList<>();
        for (int minute = 0; minute <= 10; minute++) {
            readings.add(healthyAt(NOW.minusSeconds(30).minusMinutes(minute)).processUptimeSeconds(uptimes[minute]).build());
        }
        return new HealthReadings(readings);
    }

    @Test
    void missingHostDataInTheLatestReportIsListedButStaysOk() {
        HealthAssessment assessment = assess(single(builder -> builder.hostCpu(null)));

        assertThat(assessment.state()).isEqualTo(HealthState.OK);
        assertThat(assessment.reasons()).containsExactly("Sin dato de CPU del host");
    }

    @Test
    void missingHostDataInThreeConsecutiveReportsIsWarning() {
        HealthAssessment assessment = assess(history(2, builder -> builder.hostCpu(null)));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
        assertThat(assessment.reasons()).containsExactly("Sin dato de CPU del host");
    }

    @Test
    void missingDatabaseDataInThreeConsecutiveReportsIsWarning() {
        HealthAssessment assessment = assess(history(2, builder -> builder.poolUsed(null)));

        assertThat(assessment.state()).isEqualTo(HealthState.WARNING);
        assertThat(assessment.reasons()).containsExactly("Sin dato de pool de conexiones");
    }

    @Test
    void missingDataInOnlyTheLatestOfThreeReportsStaysOk() {
        List<HealthReading> readings = new ArrayList<>(history(2, builder -> builder).newestFirst());
        readings.set(0, healthyAt(NOW.minusSeconds(30)).memoryAvailable(null).build());

        HealthAssessment assessment = assess(new HealthReadings(readings));

        assertThat(assessment.state()).isEqualTo(HealthState.OK);
    }

    @Test
    void worstSignalWinsAndReasonsListTheWorstFirst() {
        HealthAssessment assessment = assess(single(builder -> builder.serverErrors(points(2)).deadLetters(1)));

        assertThat(assessment.state()).isEqualTo(HealthState.CRITICAL);
        assertThat(assessment.reasons()).containsExactly("1 eventos en dead-letter", "Errores de servidor: 2 % de los pedidos");
    }

    private static HealthAreaAssessment areaOf(HealthAssessment assessment, HealthArea area) {
        return assessment.areas().stream().filter(entry -> entry.area() == area).findFirst().orElseThrow();
    }

    @Test
    void healthyInstanceHasFourOkAreasWithoutReasons() {
        HealthAssessment assessment = assess(single(builder -> builder));

        assertThat(assessment.areas()).extracting(HealthAreaAssessment::area)
                .containsExactly(HealthArea.HOST, HealthArea.DATABASE, HealthArea.APPLICATION, HealthArea.BACKUP);
        assertThat(assessment.areas()).allSatisfy(entry -> {
            assertThat(entry.state()).isEqualTo(HealthState.OK);
            assertThat(entry.reasons()).isEmpty();
        });
    }

    @Test
    void deadLettersMakeOnlyTheApplicationAreaCritical() {
        HealthAssessment assessment = assess(single(builder -> builder.deadLetters(3)));

        HealthAreaAssessment application = areaOf(assessment, HealthArea.APPLICATION);
        assertThat(application.state()).isEqualTo(HealthState.CRITICAL);
        assertThat(application.reasons()).containsExactly("3 eventos en dead-letter");
        assertThat(areaOf(assessment, HealthArea.HOST).state()).isEqualTo(HealthState.OK);
        assertThat(areaOf(assessment, HealthArea.DATABASE).state()).isEqualTo(HealthState.OK);
        assertThat(areaOf(assessment, HealthArea.BACKUP).state()).isEqualTo(HealthState.OK);
    }

    @Test
    void lowDiskWarnsOnlyTheHostArea() {
        HealthAssessment assessment = assess(single(builder -> builder.diskFree(points(24))));

        HealthAreaAssessment host = areaOf(assessment, HealthArea.HOST);
        assertThat(host.state()).isEqualTo(HealthState.WARNING);
        assertThat(host.reasons()).hasSize(1);
        assertThat(areaOf(assessment, HealthArea.APPLICATION).state()).isEqualTo(HealthState.OK);
    }

    @Test
    void saturatedPoolMakesTheDatabaseAreaCritical() {
        HealthAssessment assessment = assess(history(5, builder -> builder.poolUsed(points(95))));

        assertThat(areaOf(assessment, HealthArea.DATABASE).state()).isEqualTo(HealthState.CRITICAL);
        assertThat(areaOf(assessment, HealthArea.HOST).state()).isEqualTo(HealthState.OK);
    }

    @Test
    void failedBackupRunWarnsTheBackupArea() {
        HealthAssessment assessment = assess(single(builder -> builder.backupLastRunOk(false)));

        HealthAreaAssessment backup = areaOf(assessment, HealthArea.BACKUP);
        assertThat(backup.state()).isEqualTo(HealthState.WARNING);
        assertThat(backup.reasons()).containsExactly("La última corrida del backup falló");
    }

    @Test
    void areaReasonsListTheWorstSignalFirst() {
        HealthAssessment assessment = assess(single(builder -> builder.serverErrors(points(2)).deadLetters(1)));

        HealthAreaAssessment application = areaOf(assessment, HealthArea.APPLICATION);
        assertThat(application.state()).isEqualTo(HealthState.CRITICAL);
        assertThat(application.reasons()).containsExactly("1 eventos en dead-letter", "Errores de servidor: 2 % de los pedidos");
    }

    @Test
    void informativeMissingDataKeepsTheAreaOkButListsTheReason() {
        HealthAssessment assessment = assess(single(builder -> builder.poolUsed(null)));

        HealthAreaAssessment database = areaOf(assessment, HealthArea.DATABASE);
        assertThat(database.state()).isEqualTo(HealthState.OK);
        assertThat(database.reasons()).containsExactly("Sin dato de pool de conexiones");
    }

    @Test
    void silentInstanceHasNoAreas() {
        assertThat(assessor.assess(NOW.minusMinutes(16), 60, single(builder -> builder), NOW).areas()).isEmpty();
        assertThat(assessor.assess(null, null, HealthReadings.none(), NOW).areas()).isEmpty();
    }
}
