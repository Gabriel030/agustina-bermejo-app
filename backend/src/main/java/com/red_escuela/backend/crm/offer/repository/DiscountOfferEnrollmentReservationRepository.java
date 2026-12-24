package com.red_escuela.backend.crm.offer.repository;

import com.red_escuela.backend.crm.offer.entity.DiscountOfferEnrollmentReservation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DiscountOfferEnrollmentReservationRepository extends JpaRepository<DiscountOfferEnrollmentReservation, Long> {

    List<DiscountOfferEnrollmentReservation> findByProgramEnrollmentIdAndReleasedAtIsNullOrderById(Long programEnrollmentId);
}
