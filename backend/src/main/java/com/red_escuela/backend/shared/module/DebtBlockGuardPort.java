package com.red_escuela.backend.shared.module;

import java.util.Collection;

public interface DebtBlockGuardPort {

    void verifyAllowed(Long studentId, DebtBlockContext context, DebtBlockOverride override);

    void verifyAllowedInTerm(Long studentId, DebtBlockContext context, DebtBlockOverride override, Long termId);

    DebtBlockDecision decideInTerm(Long studentId, DebtBlockContext context, DebtBlockOverride override, Long termId);

    void verifyAllowedWhilePaying(Long studentId, DebtBlockContext context, DebtBlockOverride override, Collection<Long> invoiceIdsBeingPaid);
}
