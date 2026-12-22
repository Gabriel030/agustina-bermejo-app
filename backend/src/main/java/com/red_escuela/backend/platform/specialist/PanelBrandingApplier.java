package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.InstitutionBrandingApplier;
import com.red_escuela.backend.identity.exception.InvalidBrandingImageException;
import com.red_escuela.backend.platform.domain.BrandingCommandAction;
import com.red_escuela.backend.platform.domain.BrandingCommandOutcome;
import com.red_escuela.backend.platform.domain.DesiredBrandingCommand;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelBrandingApplier {

    static final String INVALID_IMAGE = "INVALID_IMAGE";
    static final String INVALID_COMMAND = "INVALID_COMMAND";

    private final InstitutionBrandingApplier brandingApplier;

    public PanelBrandingApplier(InstitutionBrandingApplier brandingApplier) {
        this.brandingApplier = brandingApplier;
    }

    public BrandingCommandOutcome apply(DesiredBrandingCommand command) {
        if (command.kind() == null || command.action() == null) {
            return BrandingCommandOutcome.rejected(command.commandId(), INVALID_COMMAND);
        }
        try {
            if (command.action() == BrandingCommandAction.SET) {
                brandingApplier.apply(command.kind().name(), command.content());
            } else {
                brandingApplier.remove(command.kind().name());
            }
            return BrandingCommandOutcome.applied(command.commandId());
        } catch (InvalidBrandingImageException failure) {
            return BrandingCommandOutcome.rejected(command.commandId(), INVALID_IMAGE);
        }
    }
}
