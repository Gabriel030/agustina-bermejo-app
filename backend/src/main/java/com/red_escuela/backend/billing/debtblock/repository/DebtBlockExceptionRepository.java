package com.red_escuela.backend.billing.debtblock.repository;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockException;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DebtBlockExceptionRepository extends JpaRepository<DebtBlockException, Long> {

    boolean existsByStudentIdAndContextAndRevokedAtIsNull(Long studentId, DebtBlockContext context);

    List<DebtBlockException> findByStudentIdOrderByGrantedAtDescIdDesc(Long studentId);
}
