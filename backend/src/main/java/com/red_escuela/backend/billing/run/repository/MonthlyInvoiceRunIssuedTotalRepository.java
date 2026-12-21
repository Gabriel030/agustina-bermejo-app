package com.red_escuela.backend.billing.run.repository;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface MonthlyInvoiceRunIssuedTotalRepository extends Repository<Invoice, Long> {

    @Query(value = """
            select item.run_id as runId, invoice.total_currency as currency, sum(invoice.total) as total
            from (select distinct monthly_invoice_run_id as run_id, unnest(invoice_ids) as invoice_id
                  from monthly_invoice_run_item where monthly_invoice_run_id in (:runIds)) item
            join invoice on invoice.id = item.invoice_id
            where invoice.document_status = 'ISSUED' and invoice.document_type = 'INVOICE'
            group by item.run_id, invoice.total_currency
            """, nativeQuery = true)
    List<MonthlyInvoiceRunIssuedTotalRow> sumIssuedTotalsByRunIds(@Param("runIds") Collection<Long> runIds);
}
