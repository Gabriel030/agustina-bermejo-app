package com.red_escuela.backend.crm.campaign.usecase;

import com.red_escuela.backend.crm.campaign.dto.CampaignResponse;
import com.red_escuela.backend.crm.campaign.specialist.CampaignEditor;
import com.red_escuela.backend.crm.campaign.specialist.CampaignReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateCampaignService implements UpdateCampaignUseCase {

    private final CampaignEditor editor;
    private final CampaignReader reader;

    public UpdateCampaignService(CampaignEditor editor, CampaignReader reader) {
        this.editor = editor;
        this.reader = reader;
    }

    @Override
    public CampaignResponse updateCampaign(UpdateCampaignCommand command) {
        editor.edit(command.campaignId(), command.terms(), command.version());
        return reader.get(command.campaignId());
    }
}
