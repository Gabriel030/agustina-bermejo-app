package com.red_escuela.backend.billing.account.dto;

import jakarta.validation.constraints.Size;

public record UndoAccountCreditAllocationRequest(@Size(max = 500) String reason) {
}
