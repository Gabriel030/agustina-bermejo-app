package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequestStatus;
import com.red_escuela.backend.billing.authorization.repository.AuthorizationRequestRepository;
import com.red_escuela.backend.billing.authorization.service.AuthorizationCallerAccess;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class PendingAuthorizationRequestCounter {

    private final AuthorizationRequestRepository repository;
    private final AuthorizationCallerAccess callerAccess;

    public PendingAuthorizationRequestCounter(AuthorizationRequestRepository repository, AuthorizationCallerAccess callerAccess) {
        this.repository = repository;
        this.callerAccess = callerAccess;
    }

    public long countPendingVisibleToCurrentCaller() {
        Long onlyRequestedBy = callerAccess.scopeOfCurrentCaller().onlyRequestedBy();
        return onlyRequestedBy == null
                ? repository.countByStatus(AuthorizationRequestStatus.PENDING)
                : repository.countByStatusAndRequestedByPersonId(AuthorizationRequestStatus.PENDING, onlyRequestedBy);
    }
}
