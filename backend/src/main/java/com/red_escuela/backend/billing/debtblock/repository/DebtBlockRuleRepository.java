package com.red_escuela.backend.billing.debtblock.repository;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockRule;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DebtBlockRuleRepository extends JpaRepository<DebtBlockRule, DebtBlockContext> {
}
