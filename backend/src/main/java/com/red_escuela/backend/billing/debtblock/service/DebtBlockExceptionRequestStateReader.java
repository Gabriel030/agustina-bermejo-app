package com.red_escuela.backend.billing.debtblock.service;

import com.red_escuela.backend.billing.authorization.domain.FoundAuthorizationRequest;
import com.red_escuela.backend.billing.authorization.service.AuthorizationRequestFinder;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockExceptionRequestState;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Component
public class DebtBlockExceptionRequestStateReader {

    private final DebtBlockExceptionRepository exceptionRepository;
    private final AuthorizationRequestFinder requestFinder;
    private final Clock clock;

    public DebtBlockExceptionRequestStateReader(DebtBlockExceptionRepository exceptionRepository, AuthorizationRequestFinder requestFinder, Clock clock) {
        this.exceptionRepository = exceptionRepository;
        this.requestFinder = requestFinder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DebtBlockExceptionRequestState readStateOf(Long studentId, DebtBlockContext context, Long termId) {
        List<DebtBlockException> exceptions = exceptionRepository.findByStudentIdAndContextAndTermIdOrderByGrantedAtDescIdDesc(studentId, context, termId);
        List<FoundAuthorizationRequest> requests = requestFinder.findNewestFirstByPayloadFields(BillingOperationType.GRANT_DEBT_BLOCK_EXCEPTION,
                Map.of("studentId", studentId, "context", context.name(), "termId", termId));
        return DebtBlockExceptionRequestState.resolve(exceptions, requests, LocalDateTime.now(clock), clock.getZone());
    }
}
