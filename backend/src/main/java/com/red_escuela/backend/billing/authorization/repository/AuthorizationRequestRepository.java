package com.red_escuela.backend.billing.authorization.repository;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequest;
import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface AuthorizationRequestRepository extends JpaRepository<AuthorizationRequest, Long>, JpaSpecificationExecutor<AuthorizationRequest> {
    List<AuthorizationRequest> findByStatusAndExpiresOnLessThanEqual(AuthorizationRequestStatus status, LocalDate date);

    @Query(value = """
            select * from authorization_request
            where operation_type = :operationType and operation_payload @> cast(:payloadFragment as jsonb)
            order by id desc
            """, nativeQuery = true)
    List<AuthorizationRequest> findByOperationTypeAndPayloadContaining(@Param("operationType") String operationType, @Param("payloadFragment") String payloadFragment);

    long countByStatus(AuthorizationRequestStatus status);

    long countByStatusAndRequestedByPersonId(AuthorizationRequestStatus status, Long requestedByPersonId);

    interface InvoiceRequestLink {
        Long getInvoiceId();

        Long getRequestId();
    }

    @Query(value = """
            select link.invoice_id as invoiceId, link.authorization_request_id as requestId
            from authorization_request_invoice link
            join authorization_request request on request.id = link.authorization_request_id
            where link.invoice_id in (:invoiceIds) and request.status = 'PENDING'
            """, nativeQuery = true)
    List<InvoiceRequestLink> findPendingRequestLinksOfInvoices(@Param("invoiceIds") Collection<Long> invoiceIds);

    @Modifying
    @Query(value = "insert into authorization_request_invoice (authorization_request_id, invoice_id) values (:requestId, :invoiceId) on conflict do nothing", nativeQuery = true)
    void linkInvoiceToRequest(@Param("requestId") Long requestId, @Param("invoiceId") Long invoiceId);
}
