package com.red_escuela.backend.crm.offer.usecase;

import com.red_escuela.backend.crm.offer.dto.DiscountOfferApprovalThresholdResponse;
import com.red_escuela.backend.crm.offer.specialist.DiscountOfferApprovalThresholdSettingEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetDiscountOfferApprovalThresholdService implements GetDiscountOfferApprovalThresholdUseCase {

    private final DiscountOfferApprovalThresholdSettingEditor editor;

    public GetDiscountOfferApprovalThresholdService(DiscountOfferApprovalThresholdSettingEditor editor) {
        this.editor = editor;
    }

    @Override
    public DiscountOfferApprovalThresholdResponse getDiscountOfferApprovalThreshold() {
        return editor.read();
    }
}
