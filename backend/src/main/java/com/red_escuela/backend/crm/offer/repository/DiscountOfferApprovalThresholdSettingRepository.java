package com.red_escuela.backend.crm.offer.repository;

import com.red_escuela.backend.crm.offer.entity.DiscountOfferApprovalThresholdSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DiscountOfferApprovalThresholdSettingRepository extends JpaRepository<DiscountOfferApprovalThresholdSetting, Short> {
}
