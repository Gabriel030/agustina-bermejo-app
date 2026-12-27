package com.red_escuela.backend.billing.recipient.repository;

import com.red_escuela.backend.billing.recipient.domain.BillingRecipientChange;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingRecipientChangeRepository extends JpaRepository<BillingRecipientChange, Long> {

    List<BillingRecipientChange> findByProfileIdOrderByChangedAtDescIdDesc(Long profileId);
}
