package com.red_escuela.backend.crm.offer.usecase;

public record GrantApprovedDiscountOffersCommand(Long studentPersonId, Long programId, Long programEnrollmentId) {
}
