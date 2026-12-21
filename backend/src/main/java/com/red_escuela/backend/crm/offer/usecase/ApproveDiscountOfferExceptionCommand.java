package com.red_escuela.backend.crm.offer.usecase;


public record ApproveDiscountOfferExceptionCommand(Long offerId, long version, String reason) {
}
