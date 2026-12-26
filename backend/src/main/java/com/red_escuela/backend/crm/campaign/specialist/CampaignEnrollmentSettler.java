package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.enrollment.api.AdmissionFollowUpTaskWriter;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class CampaignEnrollmentSettler {

    private static final String RESERVATION_REASON = "Inscripción aprobada, descuento de campaña reservado para las cuotas del año";
    private static final String REJECTION_MESSAGE = "La partida de campañas del presupuesto del año en curso no cubre el costo del descuento.";
    private static final int MAX_TASK_DESCRIPTION = 300;

    private final StudentFinder studentFinder;
    private final ProgramEnrollmentFinder enrollmentFinder;
    private final ApplicableCampaignFinder campaignFinder;
    private final CampaignConversionRecorder conversionRecorder;
    private final CampaignCostEstimator costEstimator;
    private final CampaignEnrollmentReservations reservations;
    private final SystemBillingPersonFinder systemPersonFinder;
    private final AdmissionFollowUpTaskWriter taskWriter;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public CampaignEnrollmentSettler(StudentFinder studentFinder, ProgramEnrollmentFinder enrollmentFinder, ApplicableCampaignFinder campaignFinder,
                                     CampaignConversionRecorder conversionRecorder, CampaignCostEstimator costEstimator,
                                     CampaignEnrollmentReservations reservations, SystemBillingPersonFinder systemPersonFinder,
                                     AdmissionFollowUpTaskWriter taskWriter, AuditTrail auditTrail, Clock clock) {
        this.studentFinder = studentFinder;
        this.enrollmentFinder = enrollmentFinder;
        this.campaignFinder = campaignFinder;
        this.conversionRecorder = conversionRecorder;
        this.costEstimator = costEstimator;
        this.reservations = reservations;
        this.systemPersonFinder = systemPersonFinder;
        this.taskWriter = taskWriter;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public int settle(Long studentPersonId, Long programId, Long programEnrollmentId) {
        Optional<Long> prospectId = studentFinder.findIdByPersonId(studentPersonId);
        if (prospectId.isEmpty()) {
            return 0;
        }
        LocalDate today = LocalDate.now(clock);
        Long cohortId = cohortOf(programEnrollmentId);
        List<Campaign> applicable = campaignFinder.findFor(prospectId.get(), programId, cohortId, today);
        for (Campaign campaign : applicable) {
            conversionRecorder.record(campaign.getId(), prospectId.get(), programEnrollmentId, LocalDateTime.now(clock));
            reserveDiscount(campaign, studentPersonId, programEnrollmentId, today);
        }
        return applicable.size();
    }

    private Long cohortOf(Long programEnrollmentId) {
        return enrollmentFinder.findBilling(programEnrollmentId).map(ProgramEnrollmentBilling::cohortId).orElse(null);
    }

    private void reserveDiscount(Campaign campaign, Long studentPersonId, Long programEnrollmentId, LocalDate today) {
        if (reservations.isHeld(campaign.getId(), programEnrollmentId)) {
            return;
        }
        Optional<Money> yearCost = costEstimator.estimateForYearOf(campaign, today);
        if (yearCost.isEmpty()) {
            return;
        }
        Long systemPersonId = systemPersonFinder.systemBillingPersonId();
        boolean reserved = reservations.reserve(campaign.getId(), programEnrollmentId, yearCost.get(), RESERVATION_REASON, systemPersonId);
        if (!reserved) {
            recordRejection(campaign, studentPersonId, programEnrollmentId, systemPersonId);
        }
    }

    private void recordRejection(Campaign campaign, Long studentPersonId, Long programEnrollmentId, Long systemPersonId) {
        LocalDateTime now = LocalDateTime.now(clock);
        auditTrail.record(new AuditRecord(AuditAction.CAMPAIGN_RESERVATION_REJECTED, AuditEntityType.CAMPAIGN, campaign.getId(), null,
                "enrollment=" + programEnrollmentId, REJECTION_MESSAGE));
        String description = "No se pudo reservar el descuento de la campaña \"" + campaign.getName() + "\" al inscribirse: " + REJECTION_MESSAGE;
        String bounded = description.length() > MAX_TASK_DESCRIPTION ? description.substring(0, MAX_TASK_DESCRIPTION) : description;
        taskWriter.createTask(studentPersonId, bounded, LocalDate.now(clock), campaign.getCreatedByPersonId(), systemPersonId, now);
    }
}
