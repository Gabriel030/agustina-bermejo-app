package com.red_escuela.backend.billing.account.domain;

import java.time.LocalDate;
import java.util.Optional;

public record AllocationWithUndoDate(PaymentAllocation allocation, Optional<LocalDate> undoneOn) {
}
