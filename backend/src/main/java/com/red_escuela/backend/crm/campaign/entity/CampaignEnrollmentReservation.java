package com.red_escuela.backend.crm.campaign.entity;

import com.red_escuela.backend.shared.domain.Money;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.AttributeOverrides;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "campaign_enrollment_reservation")
@Getter
@NoArgsConstructor
public class CampaignEnrollmentReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "program_enrollment_id", nullable = false)
    private Long programEnrollmentId;

    @Column(name = "budget_id", nullable = false)
    private Long budgetId;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 14, scale = 2)),
            @AttributeOverride(name = "currency", column = @Column(name = "currency", nullable = false, length = 3))})
    private Money amount;

    @Column(name = "reserved_at", nullable = false)
    private LocalDateTime reservedAt;

    @Column(name = "released_at")
    private LocalDateTime releasedAt;

    public static CampaignEnrollmentReservation hold(Long campaignId, Long programEnrollmentId, Long budgetId, Money amount, LocalDateTime now) {
        CampaignEnrollmentReservation reservation = new CampaignEnrollmentReservation();
        reservation.campaignId = campaignId;
        reservation.programEnrollmentId = programEnrollmentId;
        reservation.budgetId = budgetId;
        reservation.amount = amount;
        reservation.reservedAt = now;
        return reservation;
    }

    public void markReleased(LocalDateTime now) {
        this.releasedAt = now;
    }
}
