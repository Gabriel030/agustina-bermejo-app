package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.evaluation.policy.ApprovalPendingExpiryPolicy;
import com.red_escuela.backend.identity.api.InstitutionAcademicSettingsReader;
import com.red_escuela.backend.shared.scheduling.ScheduledJobItemCounter;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class ExpireApprovalPendingPromotionsJob {

    private static final Logger log = LoggerFactory.getLogger(ExpireApprovalPendingPromotionsJob.class);
    private static final String JOB = "ExpireApprovalPendingPromotionsJob";

    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final InstitutionAcademicSettingsReader academicSettingsReader;
    private final ApprovalPendingPromotionExpirer promotionExpirer;
    private final ApprovalPendingExpiryPolicy expiryPolicy = new ApprovalPendingExpiryPolicy();
    private final Clock clock;
    private final ScheduledJobItemCounter itemCounter;

    public ExpireApprovalPendingPromotionsJob(
            SectionEnrollmentFinder sectionEnrollmentFinder, InstitutionAcademicSettingsReader academicSettingsReader,
            ApprovalPendingPromotionExpirer promotionExpirer, Clock clock, ScheduledJobItemCounter itemCounter) {
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.academicSettingsReader = academicSettingsReader;
        this.promotionExpirer = promotionExpirer;
        this.clock = clock;
        this.itemCounter = itemCounter;
    }

    @Scheduled(cron = "0 20 3 * * *", zone = "${app.timezone}")
    @SchedulerLock(name = "ExpireApprovalPendingPromotionsJob", lockAtMostFor = "PT30M", lockAtLeastFor = "PT1M")
    public void expireDuePromotions() {
        expireDuePromotionsOn(LocalDate.now(clock));
    }

    public int expireDuePromotionsOn(LocalDate today) {
        int validityYears = academicSettingsReader.read().approvalPendingValidityYears();
        LocalDate gradedBefore = expiryPolicy.gradedBeforeWhichPromotionExpires(today, validityYears);
        List<Long> candidateIds = sectionEnrollmentFinder.findPendingPromotionIdsGradedBefore(gradedBefore);
        int expired = 0;
        for (Long enrollmentId : candidateIds) {
            expired += expireSafely(enrollmentId, today) ? 1 : 0;
        }
        log.info("Vencimiento de promociones pendientes finalizado: fecha={}, candidatas={}, vencidas={}", today, candidateIds.size(), expired);
        return expired;
    }

    private boolean expireSafely(Long enrollmentId, LocalDate today) {
        try {
            boolean expired = promotionExpirer.expire(enrollmentId, today);
            itemCounter.success(JOB);
            return expired;
        } catch (RuntimeException exception) {
            itemCounter.failure(JOB);
            log.error("No se pudo vencer la promoción pendiente: enrollmentId={}", enrollmentId, exception);
            return false;
        }
    }
}
