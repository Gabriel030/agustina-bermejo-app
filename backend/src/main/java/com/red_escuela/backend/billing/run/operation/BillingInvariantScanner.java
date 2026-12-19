package com.red_escuela.backend.billing.run.operation;

import com.red_escuela.backend.billing.run.domain.BillingInvariantCheck;
import com.red_escuela.backend.billing.run.domain.BillingInvariantViolations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class BillingInvariantScanner {
    private final JdbcTemplate jdbc;

    public BillingInvariantScanner(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public BillingInvariantViolations scan(BillingInvariantCheck check) {
        String unscoped = check.sql().replace("@INVOICES@", AccountConsistencyScanner.NO_SCOPE).replace("@ACCOUNTS@", AccountConsistencyScanner.NO_SCOPE);
        String bounded = "select q.* from (" + unscoped + ") q limit " + BillingInvariantViolations.SATURATION_LIMIT;
        List<String> details = jdbc.queryForList(bounded, String.class);
        return new BillingInvariantViolations(check, details);
    }
}
