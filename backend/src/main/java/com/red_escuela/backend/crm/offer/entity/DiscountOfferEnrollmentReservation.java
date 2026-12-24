package com.red_escuela.backend.crm.offer.entity;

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
@Table(name = "discount_offer_enrollment_reservation")
@Getter
@NoArgsConstructor
public class DiscountOfferEnrollmentReservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "discount_offer_id", nullable = false)
    private Long discountOfferId;

    @Column(name = "program_enrollment_id", nullable = false)
    private Long programEnrollmentId;

    @Column(name = "budget_id", nullable = false)
    private Long budgetId;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "amount", column = @Column(name = "amount", nullable = false, precision = 14, scale = 2)),
            @AttributeOverride(name = "currency", column = @Column(name = "currency", nullable = false, length = 3))})
    private Money amount;

    @Column(name = "is_exception", nullable = false)
    private boolean exception;

    @Column(name = "reserved_at", nullable = false)
    private LocalDateTime reservedAt;

    @Column(name = "released_at")
    private LocalDateTime releasedAt;

    public static DiscountOfferEnrollmentReservation hold(Long discountOfferId, Long programEnrollmentId, Long budgetId, Money amount,
                                                          boolean exception, LocalDateTime now) {
        DiscountOfferEnrollmentReservation reservation = new DiscountOfferEnrollmentReservation();
        reservation.discountOfferId = discountOfferId;
        reservation.programEnrollmentId = programEnrollmentId;
        reservation.budgetId = budgetId;
        reservation.amount = amount;
        reservation.exception = exception;
        reservation.reservedAt = now;
        return reservation;
    }

    public void markReleased(LocalDateTime now) {
        this.releasedAt = now;
    }
}
