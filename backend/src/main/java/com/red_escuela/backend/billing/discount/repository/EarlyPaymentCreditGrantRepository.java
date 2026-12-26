package com.red_escuela.backend.billing.discount.repository;

import com.red_escuela.backend.billing.discount.domain.EarlyPaymentCreditGrant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface EarlyPaymentCreditGrantRepository extends JpaRepository<EarlyPaymentCreditGrant, Long> {

    boolean existsByInvoiceLineIdAndPaymentAllocationId(Long invoiceLineId, Long paymentAllocationId);

    @Query("select coalesce(sum(g.creditAmount.value.amount), 0) from EarlyPaymentCreditGrant g where g.invoiceLineId = :invoiceLineId")
    BigDecimal sumCreditAmountByInvoiceLineId(@Param("invoiceLineId") Long invoiceLineId);
}
