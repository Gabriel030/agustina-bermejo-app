package com.red_escuela.backend.billing.discount.repository;

import com.red_escuela.backend.billing.discount.domain.EarlyPaymentCreditGrant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EarlyPaymentCreditGrantRepository extends JpaRepository<EarlyPaymentCreditGrant, Long> {

    boolean existsByInvoiceLineIdAndPaymentAllocationId(Long invoiceLineId, Long paymentAllocationId);
}
