package com.red_escuela.backend.identity.usecase.audit;

import com.red_escuela.backend.shared.audit.AuditLogFilter;
import com.red_escuela.backend.shared.audit.AuditLogView;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.data.domain.Sort;

public interface ListAuditLogUseCase {
    PageResponse<AuditLogView> list(AuditLogFilter filter, String actorName, String searchText, Sort sort, int page, int size);
}
