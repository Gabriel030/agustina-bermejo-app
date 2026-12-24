package com.red_escuela.backend.crm.offer.entity;

import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.persistence.PercentageConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "discount_offer_approval_threshold_setting")
public class DiscountOfferApprovalThresholdSetting {
    public static final short SINGLETON_ID = 1;
    public static final Percentage DEFAULT_THRESHOLD = Percentage.ofPoints(BigDecimal.valueOf(100));

    @Id
    @Column(name = "id")
    private Short id = SINGLETON_ID;

    @Convert(converter = PercentageConverter.class)
    @Column(name = "threshold_share", nullable = false)
    private Percentage thresholdShare = DEFAULT_THRESHOLD;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;
}
