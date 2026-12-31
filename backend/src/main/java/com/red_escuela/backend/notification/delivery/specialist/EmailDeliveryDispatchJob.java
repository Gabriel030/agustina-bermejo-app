package com.red_escuela.backend.notification.delivery.specialist;

import java.util.Optional;
import com.red_escuela.backend.academicstructure.api.BusinessDayCalendar;
import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryChannel;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;
import com.red_escuela.backend.notification.delivery.domain.EmailDispatchSettings;
import com.red_escuela.backend.notification.delivery.domain.EmailDispatchWindow;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import com.red_escuela.backend.shared.scheduling.ScheduledJobFailureCounter;
import io.micrometer.core.instrument.MeterRegistry;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Component
public class EmailDeliveryDispatchJob {

    private static final Logger log = LoggerFactory.getLogger(EmailDeliveryDispatchJob.class);
    private static final List<DeliveryStatus> WAITING = List.of(DeliveryStatus.QUEUED, DeliveryStatus.DEFERRED);
    private static final int MAX_DAYS_TO_NEXT_BUSINESS_DAY = 30;

    private final NotificationDeliveryRepository deliveryRepository;
    private final EmailDispatchPlanRecorder planningService;
    private final EmailDispatchSettingsSource settingsSource;
    private final EmailDeliveryChannel emailChannel;
    private final BusinessDayCalendar businessDayCalendar;
    private final Clock clock;
    private final ScheduledJobFailureCounter failureCounter;

    public EmailDeliveryDispatchJob(NotificationDeliveryRepository deliveryRepository, EmailDispatchPlanRecorder planningService,
                                    EmailDispatchSettingsSource settingsSource, EmailDeliveryChannel emailChannel, BusinessDayCalendar businessDayCalendar,
                                    Clock clock, MeterRegistry meterRegistry) {
        this.deliveryRepository = deliveryRepository;
        this.planningService = planningService;
        this.settingsSource = settingsSource;
        this.emailChannel = emailChannel;
        this.businessDayCalendar = businessDayCalendar;
        this.clock = clock;
        this.failureCounter = new ScheduledJobFailureCounter(meterRegistry);
    }

    @Scheduled(cron = "0 */10 * * * MON-FRI", zone = "${app.timezone}")
    @SchedulerLock(name = "EmailDeliveryDispatchJob", lockAtMostFor = "PT20M", lockAtLeastFor = "PT1M")
    public void run() {
        dispatchDueEmails();
    }

    public int dispatchDueEmails() {
        LocalDate today = LocalDate.now(clock);
        if (!businessDayCalendar.isBusinessDay(today)) {
            log.debug("Despacho de mails omitido: {} no es dia habil", today);
            return 0;
        }
        EmailDispatchSettings settings = settingsSource.settingsEffectiveOn(today);
        EmailDispatchWindow window = settings.window();
        if (!window.isOpenAt(LocalTime.now(clock))
                && settingsSource.policyWindowsEffectiveOn(today).stream().noneMatch(policyWindow -> policyWindow.isOpenAt(LocalTime.now(clock)))) {
            warnIfPendingAfterWindowClosed(today, window);
            return 0;
        }
        if (emailChannel.isMailCircuitOpen()) {
            log.warn("Despacho de mails omitido: circuito de mail abierto fecha={}", today);
            return 0;
        }
        List<Long> toSend = planningService.planAndApplyFor(today, settings, nextBusinessDayAfter(today));
        int attempted = 0;
        for (Long id : toSend) {
            Optional<EmailDispatchWindow> ownWindow = planningService.ownWindowOf(id, today);
            if (ownWindow.isPresent() && !ownWindow.get().isOpenAt(LocalTime.now(clock))) {
                continue;
            }
            if (ownWindow.isEmpty() && !window.isOpenAt(LocalTime.now(clock))) {
                log.warn("La franja de envio de mails se cerro con {} mails planificados sin enviar fecha={}", toSend.size() - attempted, today);
                return attempted;
            }
            if (emailChannel.isMailCircuitOpen()) {
                log.warn("Circuito de mail abierto, se corta el lote con {} mails sin enviar fecha={}", toSend.size() - attempted, today);
                return attempted;
            }
            if (planningService.suppressBeforeSending(id, today)) {
                continue;
            }
            dispatchOne(id);
            attempted++;
        }
        return attempted;
    }

    private LocalDate nextBusinessDayAfter(LocalDate today) {
        LocalDate candidate = today.plusDays(1);
        for (int tried = 0; tried < MAX_DAYS_TO_NEXT_BUSINESS_DAY; tried++) {
            if (businessDayCalendar.isBusinessDay(candidate)) {
                return candidate;
            }
            candidate = candidate.plusDays(1);
        }
        throw new IllegalStateException("There is no business day within " + MAX_DAYS_TO_NEXT_BUSINESS_DAY + " days after " + today);
    }

    private void dispatchOne(Long id) {
        try {
            emailChannel.dispatchDelivery(id);
        } catch (RuntimeException failure) {
            failureCounter.record("EmailDeliveryDispatchJob", failure);
            log.warn("Fallo el despacho de la entrega {} causa={}", id, failure.getClass().getSimpleName());
        }
    }

    private void warnIfPendingAfterWindowClosed(LocalDate today, EmailDispatchWindow window) {
        if (LocalTime.now(clock).isBefore(window.end()) || LocalTime.now(clock).isAfter(window.end().plusHours(1))) {
            return;
        }
        boolean pending = !deliveryRepository.findDispatchableIds(DeliveryChannel.EMAIL, DeliveryCategory.COLLECTION_REMINDER, WAITING, today, clock.instant(), 0L, PageRequest.of(0, 1)).isEmpty();
        if (pending) {
            log.warn("La franja de envio de mails se cerro con entregas pendientes fecha={}", today);
        }
    }
}
