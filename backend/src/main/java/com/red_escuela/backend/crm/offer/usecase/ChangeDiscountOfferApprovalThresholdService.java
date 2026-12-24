package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferApprovalThresholdResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferApprovalThresholdSettingEditor;
import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.domain.Percentage;

@UseCase
public class ChangeDiscountOfferApprovalThresholdService implements ChangeDiscountOfferApprovalThresholdUseCase {

    private final DiscountOfferApprovalThresholdSettingEditor editor;

    public ChangeDiscountOfferApprovalThresholdService(DiscountOfferApprovalThresholdSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public DiscountOfferApprovalThresholdResponse changeDiscountOfferApprovalThreshold(Percentage thresholdPercent) {
        return editor.change(thresholdPercent);
    }
}
