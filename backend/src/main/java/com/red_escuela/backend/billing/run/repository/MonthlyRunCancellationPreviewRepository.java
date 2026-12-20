package com.red_escuela.backend.billing.run.repository;

import com.red_escuela.backend.billing.run.domain.MonthlyRunCancellationPreview;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MonthlyRunCancellationPreviewRepository extends JpaRepository<MonthlyRunCancellationPreview, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select preview from MonthlyRunCancellationPreview preview where preview.id = :id and preview.monthlyInvoiceRunId = :runId")
    Optional<MonthlyRunCancellationPreview> findByIdAndRunIdForUpdate(@Param("id") Long id, @Param("runId") Long runId);
}
