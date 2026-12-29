package com.red_escuela.backend.billing.run.service;

import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRun;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItem;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItemResult;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunMode;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunStatus;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunItemRepository;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunRepository;
import java.util.Set;
import com.red_escuela.backend.billing.run.domain.NightlyBillingRun;
import com.red_escuela.backend.billing.run.domain.NightlyBillingRunStatus;
import com.red_escuela.backend.billing.run.domain.NightlyBillingSchedule;
import com.red_escuela.backend.billing.run.dto.BillingRunAlertResponse;
import com.red_escuela.backend.billing.run.dto.BillingRunAlertType;
import com.red_escuela.backend.billing.run.exception.InvalidBillingRunRangeException;
import com.red_escuela.backend.billing.run.repository.NightlyBillingRunRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class BillingRunAlertReader {
    private static final int DEFAULT_RANGE_DAYS = 30;
    private static final Map<NightlyBillingRunStatus, BillingRunAlertType> ALERT_TYPE_BY_STATUS = Map.of(
            NightlyBillingRunStatus.FAILED, BillingRunAlertType.NIGHTLY_RUN_FAILED,
            NightlyBillingRunStatus.COMPLETED_WITH_ERRORS, BillingRunAlertType.NIGHTLY_RUN_COMPLETED_WITH_ERRORS);
    private static final Map<BillingRunAlertType, String> MESSAGE_BY_TYPE = Map.of(
            BillingRunAlertType.NIGHTLY_RUN_FAILED, "El proceso nocturno falló y se detuvo",
            BillingRunAlertType.NIGHTLY_RUN_COMPLETED_WITH_ERRORS, "El proceso nocturno terminó con errores",
            BillingRunAlertType.NIGHTLY_RUN_MISSED, "El proceso nocturno no corrió",
            BillingRunAlertType.MONTHLY_INVOICE_RUN_MISSED, "La corrida mensual no corrió",
            BillingRunAlertType.MONTHLY_INVOICE_ITEM_RETRIES_EXHAUSTED, "La corrida mensual agotó los reintentos de algunas inscripciones");
    private static final CronExpression WATCHDOG_CRON = CronExpression.parse(NightlyBillingSchedule.WATCHDOG_CRON);

    private final NightlyBillingRunRepository nightlyRunRepository;
    private final MonthlyInvoiceRunRepository monthlyRunRepository;
    private final MonthlyInvoiceRunItemRepository monthlyItemRepository;
    private final Clock clock;

    public BillingRunAlertReader(NightlyBillingRunRepository nightlyRunRepository, MonthlyInvoiceRunRepository monthlyRunRepository,
                                 MonthlyInvoiceRunItemRepository monthlyItemRepository, Clock clock) {
        this.monthlyRunRepository = monthlyRunRepository;
        this.monthlyItemRepository = monthlyItemRepository;
        this.nightlyRunRepository = nightlyRunRepository;
        this.clock = clock;
    }
    public List<BillingRunAlertResponse> listBillingRunAlerts(LocalDate from, LocalDate to) {
        LocalDate today = LocalDate.now(clock);
        LocalDate upperBound = Optional.ofNullable(to).orElse(today);
        LocalDate lowerBound = Optional.ofNullable(from).orElse(upperBound.minusDays(DEFAULT_RANGE_DAYS));
        rejectInvertedRange(lowerBound, upperBound);
        List<NightlyBillingRun> runs = nightlyRunRepository.findByBusinessDateBetweenNewestFirst(lowerBound, upperBound);
        Stream<BillingRunAlertResponse> alertsOfRuns = runs.stream().filter(run -> ALERT_TYPE_BY_STATUS.containsKey(run.getStatus())).map(this::alertOfRun);
        Stream<BillingRunAlertResponse> alertsOfMissedNights = findMissedBusinessDates(runs, lowerBound, upperBound, today).stream()
                .map(date -> alertOf(BillingRunAlertType.NIGHTLY_RUN_MISSED, date, null));
        Stream<BillingRunAlertResponse> alertsOfNights = Stream.concat(alertsOfRuns, alertsOfMissedNights);
        Stream<BillingRunAlertResponse> alertsOfMonths = Stream.concat(findMissedMonthlyRuns(lowerBound, upperBound), findExhaustedRetries(lowerBound, upperBound));
        return Stream.concat(alertsOfNights, alertsOfMonths).sorted(Comparator.comparing(BillingRunAlertResponse::businessDate).reversed()).toList();
    }

    private static void rejectInvertedRange(LocalDate lowerBound, LocalDate upperBound) {
        Optional.of(lowerBound).filter(lower -> lower.isAfter(upperBound)).ifPresent(lower -> {
            throw new InvalidBillingRunRangeException();
        });
    }

    private BillingRunAlertResponse alertOfRun(NightlyBillingRun run) {
        return alertOf(ALERT_TYPE_BY_STATUS.get(run.getStatus()), run.getBusinessDate(), run.getId());
    }

    private static BillingRunAlertResponse alertOf(BillingRunAlertType type, LocalDate businessDate, Long nightlyRunId) {
        return new BillingRunAlertResponse(type, businessDate, nightlyRunId, MESSAGE_BY_TYPE.get(type), null);
    }

    private Stream<BillingRunAlertResponse> findMissedMonthlyRuns(LocalDate lowerBound, LocalDate upperBound) {
        Set<LocalDate> periodsWithRun = monthlyRunRepository
                .findByModeAndStatusNotAndPeriodBetween(MonthlyInvoiceRunMode.REAL, MonthlyInvoiceRunStatus.FAILED, lowerBound, upperBound).stream()
                .map(MonthlyInvoiceRun::getPeriod)
                .collect(Collectors.toSet());
        LocalDateTime now = LocalDateTime.now(clock);
        return monthlyRunRepository.findFirstByModeOrderByPeriodAsc(MonthlyInvoiceRunMode.REAL).stream()
                .flatMap(first -> lowerBound.datesUntil(upperBound.plusDays(1))
                        .filter(date -> date.getDayOfMonth() == 1 && !date.isBefore(first.getPeriod())))
                .filter(period -> !periodsWithRun.contains(period))
                .filter(period -> watchdogHasAlreadyLookedAt(period, now))
                .map(period -> alertOf(BillingRunAlertType.MONTHLY_INVOICE_RUN_MISSED, period, null));
    }

    private Stream<BillingRunAlertResponse> findExhaustedRetries(LocalDate lowerBound, LocalDate upperBound) {
        Map<Long, LocalDate> businessDateByRunId = monthlyRunRepository.findByBusinessDateBetween(lowerBound, upperBound).stream()
                .collect(Collectors.toMap(MonthlyInvoiceRun::getId, MonthlyInvoiceRun::getBusinessDate));
        BillingRunAlertType type = BillingRunAlertType.MONTHLY_INVOICE_ITEM_RETRIES_EXHAUSTED;
        return monthlyItemRepository.findByResultAndMonthlyInvoiceRunIdIn(MonthlyInvoiceRunItemResult.RETRIES_EXHAUSTED, businessDateByRunId.keySet()).stream()
                .map(MonthlyInvoiceRunItem::getMonthlyInvoiceRunId)
                .distinct()
                .map(runId -> new BillingRunAlertResponse(type, businessDateByRunId.get(runId), null, MESSAGE_BY_TYPE.get(type), runId));
    }

    private List<LocalDate> findMissedBusinessDates(List<NightlyBillingRun> runsInRange, LocalDate lowerBound, LocalDate upperBound, LocalDate today) {
        Map<LocalDate, NightlyBillingRun> runByDate = runsInRange.stream().collect(Collectors.toMap(NightlyBillingRun::getBusinessDate, Function.identity()));
        LocalDate firstDayWithHistory = nightlyRunRepository.findFirstByOrderByBusinessDateAsc().map(NightlyBillingRun::getBusinessDate).orElse(today.plusDays(1));
        LocalDate firstCandidate = lowerBound.isAfter(firstDayWithHistory) ? lowerBound : firstDayWithHistory;
        LocalDateTime now = LocalDateTime.now(clock);
        if (firstCandidate.isAfter(upperBound)) {
            return List.of();
        }
        return firstCandidate.datesUntil(upperBound.plusDays(1))
                .filter(date -> !runByDate.containsKey(date))
                .filter(date -> watchdogHasAlreadyLookedAt(date, now))
                .toList();
    }

    private static boolean watchdogHasAlreadyLookedAt(LocalDate businessDate, LocalDateTime now) {
        LocalDateTime watchdogMoment = WATCHDOG_CRON.next(businessDate.atStartOfDay().minusSeconds(1));
        return !now.isBefore(watchdogMoment);
    }
}
