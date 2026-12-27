package com.red_escuela.backend.billing.recipient.repository;

import com.red_escuela.backend.billing.recipient.domain.BillingRecipientProfile;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BillingRecipientProfileRepository extends JpaRepository<BillingRecipientProfile, Long> {

    Optional<BillingRecipientProfile> findByPersonId(Long personId);
}
