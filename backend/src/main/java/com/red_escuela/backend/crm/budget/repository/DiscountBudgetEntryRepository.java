package com.red_escuela.backend.crm.budget.repository;

import com.red_escuela.backend.crm.budget.entity.DiscountBudgetEntry;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountBudgetEntryRepository extends JpaRepository<DiscountBudgetEntry, Long> {
}
