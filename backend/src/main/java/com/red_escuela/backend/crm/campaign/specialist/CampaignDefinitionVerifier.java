package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.campaign.domain.CampaignKind;
import com.red_escuela.backend.crm.campaign.entity.Campaign;
import com.red_escuela.backend.crm.campaign.exception.CampaignDefinitionTypeNotAllowedException;
import com.red_escuela.backend.crm.campaign.exception.CampaignDefinitionUnavailableException;
import com.red_escuela.backend.crm.campaign.exception.CampaignOutsideDefinitionWindowException;
import com.red_escuela.backend.shared.module.DiscountCatalogPort;
import com.red_escuela.backend.shared.module.DiscountDefinitionSummary;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CampaignDefinitionVerifier {

    private final DiscountCatalogPort catalogPort;

    public CampaignDefinitionVerifier(DiscountCatalogPort catalogPort) {
        this.catalogPort = catalogPort;
    }

    @Transactional(readOnly = true)
    public CampaignKind kindOf(Long discountDefinitionId) {
        DiscountDefinitionSummary definition = requireAvailable(discountDefinitionId);
        return CampaignKind.of(definition.kind());
    }

    @Transactional(readOnly = true)
    public void verifyActivatable(Campaign campaign) {
        DiscountDefinitionSummary definition = requireAvailable(campaign.getDiscountDefinitionId());
        CampaignKind definitionKind = CampaignKind.of(definition.kind());
        if (definitionKind != campaign.getKind()) {
            throw new CampaignDefinitionTypeNotAllowedException();
        }
        if (!definition.windowContains(campaign.getValidFrom(), campaign.getValidTo())) {
            throw new CampaignOutsideDefinitionWindowException();
        }
    }

    private DiscountDefinitionSummary requireAvailable(Long discountDefinitionId) {
        return catalogPort.findDefinition(discountDefinitionId)
                .filter(definition -> !definition.archived())
                .orElseThrow(CampaignDefinitionUnavailableException::new);
    }
}
