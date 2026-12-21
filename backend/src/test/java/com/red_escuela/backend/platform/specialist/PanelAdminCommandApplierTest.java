package com.red_escuela.backend.platform.specialist;

import com.red_escuela.backend.identity.api.DirectorAdministrator;
import com.red_escuela.backend.identity.exception.DirectorNotFoundException;
import com.red_escuela.backend.identity.exception.EmailAlreadyExistsException;
import com.red_escuela.backend.identity.exception.LastActiveDirectorException;
import com.red_escuela.backend.platform.domain.AdminCommandOutcome;
import com.red_escuela.backend.platform.domain.AdminCommandType;
import com.red_escuela.backend.platform.domain.DesiredAdminCommand;
import com.red_escuela.backend.shared.domain.DocumentType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PanelAdminCommandApplierTest {

    private final DirectorAdministrator administrator = mock(DirectorAdministrator.class);
    private final PanelAdminCommandApplier applier = new PanelAdminCommandApplier(administrator);

    @Test
    void creationIsAppliedThroughTheDirectorAdministrator() {
        DesiredAdminCommand command = new DesiredAdminCommand(1L, AdminCommandType.CREATE, "Ana", "Paz", "ana@example.org", "DNI", "30111222");

        assertThat(applier.apply(command)).isEqualTo(AdminCommandOutcome.applied(1L));
        verify(administrator).create("Ana", "Paz", "ana@example.org", DocumentType.DNI, "30111222");
    }

    @Test
    void deactivationOfTheLastActiveDirectorIsRejectedWithItsCode() {
        doThrow(new LastActiveDirectorException()).when(administrator).deactivate("ana@example.org");

        AdminCommandOutcome outcome = applier.apply(new DesiredAdminCommand(2L, AdminCommandType.DEACTIVATE, null, null, "ana@example.org", null, null));

        assertThat(outcome).isEqualTo(AdminCommandOutcome.rejected(2L, "LAST_ACTIVE_ADMIN"));
    }

    @Test
    void anEmailOfSomeoneElseAndAnUnknownDirectorAreRejectedWithDistinctCodes() {
        doThrow(new EmailAlreadyExistsException("ana@example.org")).when(administrator).create("Ana", "Paz", "ana@example.org", DocumentType.DNI, "30111222");
        doThrow(new DirectorNotFoundException()).when(administrator).resendAccess("leo@example.org");

        assertThat(applier.apply(new DesiredAdminCommand(3L, AdminCommandType.CREATE, "Ana", "Paz", "ana@example.org", "DNI", "30111222")).rejectionCode())
                .isEqualTo("EMAIL_IN_USE");
        assertThat(applier.apply(new DesiredAdminCommand(4L, AdminCommandType.RESEND_ACCESS, null, null, "leo@example.org", null, null)).rejectionCode())
                .isEqualTo("ADMIN_NOT_FOUND");
    }

    @Test
    void anUnknownDocumentTypeIsRejectedAsInvalid() {
        AdminCommandOutcome outcome = applier.apply(new DesiredAdminCommand(5L, AdminCommandType.CREATE, "Ana", "Paz", "ana@example.org", "CUIT", "1"));

        assertThat(outcome.rejectionCode()).isEqualTo("INVALID_COMMAND");
    }
}
