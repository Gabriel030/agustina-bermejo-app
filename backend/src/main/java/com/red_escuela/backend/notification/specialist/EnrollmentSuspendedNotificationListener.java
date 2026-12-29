package com.red_escuela.backend.notification.specialist;

import com.red_escuela.backend.billing.events.EnrollmentSuspendedEvent;
import com.red_escuela.backend.billing.events.SuspensionLiftedEvent.EnrollmentType;
import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryContent;
import com.red_escuela.backend.notification.delivery.domain.DeliveryEnvelope;
import com.red_escuela.backend.notification.delivery.specialist.DeliveryRequest;
import com.red_escuela.backend.notification.delivery.specialist.NotificationDeliveryEnqueuer;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.event.service.ProcessedEffectGuard;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;
import java.util.stream.Collectors;

@Component
public class EnrollmentSuspendedNotificationListener {
    static final String STUDENT_HANDLER = "EnrollmentSuspendedNotificationListener.notifyStudent";
    private static final Locale ARGENTINA = Locale.of("es", "AR");

    private final ProcessedEffectGuard effectGuard;
    private final NotificationDeliveryEnqueuer deliveryService;
    private final Clock clock;

    public EnrollmentSuspendedNotificationListener(ProcessedEffectGuard effectGuard, NotificationDeliveryEnqueuer deliveryService, Clock clock) {
        this.effectGuard = effectGuard;
        this.deliveryService = deliveryService;
        this.clock = clock;
    }

    @ApplicationModuleListener
    public void notifyStudent(EnrollmentSuspendedEvent event) {
        effectGuard.runEffectOnce(event, STUDENT_HANDLER, () -> deliveryService.enqueue(requestFor(event)));
    }

    private DeliveryRequest requestFor(EnrollmentSuspendedEvent event) {
        boolean program = event.enrollmentType() == EnrollmentType.PROGRAM;
        String amounts = event.overdueAmounts().stream().map(EnrollmentSuspendedNotificationListener::formatted).collect(Collectors.joining(" y "));
        String message = "Tu inscripción " + (program ? "a la carrera " : "al curso ") + event.enrollmentName()
                + " está suspendida: mientras tanto no se emiten cuotas. Para levantarla, pagá " + amounts + " vencidos.";
        DeliveryEnvelope envelope = new DeliveryEnvelope("suspension:" + event.eventId(), DeliveryCategory.ANNOUNCEMENT,
                NotificationType.SUSPENSION_APPLIED.name(), DeliveryEnvelope.HIGHEST_PRIORITY, event.studentPersonId(),
                program ? "ProgramEnrollment" : "CourseEnrollment", event.enrollmentId(), LocalDate.now(clock));
        return new DeliveryRequest(envelope, NotificationType.SUSPENSION_APPLIED, DeliveryContent.forInApp(message),
                DeliveryContent.forEmail("Tu inscripción está suspendida", message, null), false);
    }

    private static String formatted(Money money) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(ARGENTINA));
        return money.currency() + " " + format.format(money.amount());
    }
}
