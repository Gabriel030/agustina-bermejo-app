package com.red_escuela.backend.enrollment.service;

import java.time.Clock;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.shared.scheduling.ScheduledJobItemCounter;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import java.time.LocalDate;
import java.util.List;

@Service
public class CourseEnrollmentWaitlistExpiryJob {
    private static final Logger log = LoggerFactory.getLogger(CourseEnrollmentWaitlistExpiryJob.class);
    private static final String JOB = "CourseEnrollmentWaitlistExpiryJob";

    private final CourseCatalogFinder courseCatalogFinder;
    private final CourseWaitlistExpiration courseWaitlistExpiration;
    private final Clock clock;
    private final ScheduledJobItemCounter itemCounter;

    private final CourseSeatHolds seatHolds;
    private final CourseEnrollmentRepository courseEnrollmentRepository;

    public CourseEnrollmentWaitlistExpiryJob(CourseCatalogFinder courseCatalogFinder, CourseWaitlistExpiration courseWaitlistExpiration, Clock clock, ScheduledJobItemCounter itemCounter,
                                             CourseSeatHolds seatHolds, CourseEnrollmentRepository courseEnrollmentRepository) {
        this.courseEnrollmentRepository = courseEnrollmentRepository;
        this.seatHolds = seatHolds;
        this.courseCatalogFinder = courseCatalogFinder;
        this.courseWaitlistExpiration = courseWaitlistExpiration;
        this.clock = clock;
        this.itemCounter = itemCounter;
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "CourseEnrollmentWaitlistExpiryJob", lockAtMostFor = "PT30M")
    public void expireWaitlists() {
        releaseExpiredSeatHolds();
        LocalDate today = LocalDate.now(clock);
        log.info("Vencimiento de listas de espera iniciado: fecha={}", today);
        long start = System.currentTimeMillis();
        int candidates = 0;
        int processed = 0;
        int failed = 0;
        for (Long editionId : findEditionIdsPastWaitlistDeadline(today)) {
            candidates++;
            try {
                courseWaitlistExpiration.expire(editionId);
                processed++;
                itemCounter.success(JOB);
            } catch (RuntimeException e) {
                failed++;
                itemCounter.failure(JOB);
                log.error("No se pudo vencer la lista de espera de la comisión de curso {}", editionId, e);
            }
        }
        log.info("Vencimiento de listas de espera finalizado: candidatas={}, procesadas={}, fallidas={}, duracion={}ms",
                candidates, processed, failed, System.currentTimeMillis() - start);
    }

    private List<Long> findEditionIdsPastWaitlistDeadline(LocalDate today) {
        return courseEnrollmentRepository.findEditionIdsWithWaitlist(EnrollmentStatus.WAITLISTED).stream()
                .filter(editionId -> courseCatalogFinder.hasEditionWaitlistDeadlinePassed(editionId, today))
                .toList();
    }

    private void releaseExpiredSeatHolds() {
        for (Long enrollmentId : seatHolds.findExpiredSeatHoldIds()) {
            try {
                seatHolds.releaseExpiredSeat(enrollmentId);
                itemCounter.success(JOB);
            } catch (RuntimeException e) {
                itemCounter.failure(JOB);
                log.error("No se pudo liberar la reserva de la matriculación {}", enrollmentId, e);
            }
        }
    }
}
