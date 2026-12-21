package com.red_escuela.backend.billing.run.repository;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface MonthlyInvoiceRunIssuedTotalRepository extends Repository<Invoice, Long> {

    @Query(value = """
            select monthly_invoice_run_id as runId, total_currency as currency, sum(total) as total
            from invoice
            where monthly_invoice_run_id in (:runIds) and document_status = 'ISSUED'
            group by monthly_invoice_run_id, total_currency
            """, nativeQuery = true)
    List<MonthlyInvoiceRunIssuedTotalRow> sumIssuedTotalsByRunIds(@Param("runIds") Collection<Long> runIds);
}
