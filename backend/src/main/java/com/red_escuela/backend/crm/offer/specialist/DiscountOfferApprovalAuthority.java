package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferAboveApprovalThresholdException;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class DiscountOfferApprovalAuthority {

    private static final String ABOVE_THRESHOLD_PERMISSION = "crm.approve_discount_offer_above_threshold";

    private final DiscountOfferApprovalThresholdSettingEditor thresholdEditor;
    private final PermissionGate permissionGate;

    public DiscountOfferApprovalAuthority(DiscountOfferApprovalThresholdSettingEditor thresholdEditor, PermissionGate permissionGate) {
        this.thresholdEditor = thresholdEditor;
        this.permissionGate = permissionGate;
    }

    public void requireCanApprove(DiscountOffer offer) {
        Percentage threshold = thresholdEditor.currentThreshold();
        if (!offer.exceeds(threshold)) {
            return;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!permissionGate.allows(authentication, ABOVE_THRESHOLD_PERMISSION)) {
            throw new DiscountOfferAboveApprovalThresholdException();
        }
    }
}
