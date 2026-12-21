package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.DirectorAdministrator;
import com.red_escuela.backend.identity.exception.DirectorNotFoundException;
import com.red_escuela.backend.identity.exception.DniAlreadyExistsException;
import com.red_escuela.backend.identity.exception.EmailAlreadyExistsException;
import com.red_escuela.backend.identity.exception.LastActiveDirectorException;
import com.red_escuela.backend.platform.domain.AdminCommandOutcome;
import com.red_escuela.backend.platform.domain.DesiredAdminCommand;
import com.red_escuela.backend.shared.domain.DocumentType;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.platform.panel-client", name = "enabled", havingValue = "true")
public class PanelAdminCommandApplier {

    static final String EMAIL_IN_USE = "EMAIL_IN_USE";
    static final String DOCUMENT_IN_USE = "DOCUMENT_IN_USE";
    static final String ADMIN_NOT_FOUND = "ADMIN_NOT_FOUND";
    static final String LAST_ACTIVE_ADMIN = "LAST_ACTIVE_ADMIN";
    static final String INVALID_COMMAND = "INVALID_COMMAND";

    private final DirectorAdministrator directorAdministrator;

    public PanelAdminCommandApplier(DirectorAdministrator directorAdministrator) {
        this.directorAdministrator = directorAdministrator;
    }

    public AdminCommandOutcome apply(DesiredAdminCommand command) {
        try {
            switch (command.type()) {
                case CREATE -> directorAdministrator.create(
                        command.firstName(), command.lastName(), command.email(), DocumentType.valueOf(command.documentType()), command.documentNumber());
                case DEACTIVATE -> directorAdministrator.deactivate(command.email());
                case RESEND_ACCESS -> directorAdministrator.resendAccess(command.email());
            }
            return AdminCommandOutcome.applied(command.commandId());
        } catch (EmailAlreadyExistsException failure) {
            return AdminCommandOutcome.rejected(command.commandId(), EMAIL_IN_USE);
        } catch (DniAlreadyExistsException failure) {
            return AdminCommandOutcome.rejected(command.commandId(), DOCUMENT_IN_USE);
        } catch (DirectorNotFoundException failure) {
            return AdminCommandOutcome.rejected(command.commandId(), ADMIN_NOT_FOUND);
        } catch (LastActiveDirectorException failure) {
            return AdminCommandOutcome.rejected(command.commandId(), LAST_ACTIVE_ADMIN);
        } catch (IllegalArgumentException failure) {
            return AdminCommandOutcome.rejected(command.commandId(), INVALID_COMMAND);
        }
    }
}
