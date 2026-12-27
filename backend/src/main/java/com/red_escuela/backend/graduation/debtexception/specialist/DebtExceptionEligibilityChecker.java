package com.red_escuela.backend.graduation.debtexception.specialist;

import com.red_escuela.backend.billing.api.StudentOutstandingDebtQuery;
import com.red_escuela.backend.graduation.debtexception.exception.StudentWithoutDebtException;
import com.red_escuela.backend.graduation.debtexception.policy.DebtExceptionEligibilityPolicy;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;

@Component
public class DebtExceptionEligibilityChecker {

    private final StudentOutstandingDebtQuery studentOutstandingDebtQuery;
    private final DebtExceptionEligibilityPolicy eligibilityPolicy = new DebtExceptionEligibilityPolicy();

    public DebtExceptionEligibilityChecker(StudentOutstandingDebtQuery studentOutstandingDebtQuery) {
        this.studentOutstandingDebtQuery = studentOutstandingDebtQuery;
    }

    public void requireStudentWithDebt(Long studentId) {
        Money outstandingDebt = studentOutstandingDebtQuery.outstandingDebtOf(studentId).totalDue();
        if (!eligibilityPolicy.isEligible(outstandingDebt)) {
            throw new StudentWithoutDebtException();
        }
    }
}
