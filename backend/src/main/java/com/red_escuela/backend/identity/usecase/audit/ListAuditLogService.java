package com.red_escuela.backend.identity.usecase.audit;

import com.red_escuela.backend.identity.service.AuditActorNameResolver;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.audit.ActorNameTerm;
import com.red_escuela.backend.shared.audit.AuditLogFilter;
import com.red_escuela.backend.shared.audit.AuditLogView;
import com.red_escuela.backend.shared.audit.service.AuditLogReader;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Sort;

@UseCase
public class ListAuditLogService implements ListAuditLogUseCase {

    private final AuditLogReader auditLogReader;
    private final AuditActorNameResolver auditActorNameResolver;

    public ListAuditLogService(AuditLogReader auditLogReader, AuditActorNameResolver auditActorNameResolver) {
        this.auditLogReader = auditLogReader;
        this.auditActorNameResolver = auditActorNameResolver;
    }

    @Override
    public PageResponse<AuditLogView> list(AuditLogFilter filter, String actorName, String searchText, Sort sort, int page, int size) {
        AuditLogFilter byActor = ActorNameTerm.parse(actorName)
                .map(term -> filter.restrictedToActors(auditActorNameResolver.findPersonIdsByName(term, ActorNameTerm.MAX_MATCHES)))
                .orElse(filter);
        AuditLogFilter effectiveFilter = ActorNameTerm.parse(searchText)
                .map(term -> byActor.searchingFor(term, auditActorNameResolver.findPersonIdsByName(term, ActorNameTerm.MAX_MATCHES)))
                .orElse(byActor);
        return auditLogReader.search(effectiveFilter, sort, page, size, auditActorNameResolver::resolve);
    }
}
