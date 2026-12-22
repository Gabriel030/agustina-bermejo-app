package com.red_escuela.backend.crm.offer.usecase;


public record RejectDiscountOfferCommand(Long offerId, long version, String reason) {
}
