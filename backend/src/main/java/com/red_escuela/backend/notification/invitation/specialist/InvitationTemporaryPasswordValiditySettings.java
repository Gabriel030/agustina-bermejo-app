package com.red_escuela.backend.notification.invitation.specialist;

import com.red_escuela.backend.identity.api.InvitationTemporaryPasswordValidityReader;
import com.red_escuela.backend.identity.api.InvitationTemporaryPasswordValidityWriter;
import com.red_escuela.backend.notification.invitation.domain.InvitationTemporaryPasswordValidity;
import org.springframework.stereotype.Component;

@Component
public class InvitationTemporaryPasswordValiditySettings {

    private final InvitationTemporaryPasswordValidityReader reader;
    private final InvitationTemporaryPasswordValidityWriter writer;

    public InvitationTemporaryPasswordValiditySettings(InvitationTemporaryPasswordValidityReader reader,
                                                       InvitationTemporaryPasswordValidityWriter writer) {
        this.reader = reader;
        this.writer = writer;
    }

    public InvitationTemporaryPasswordValidity read() {
        return new InvitationTemporaryPasswordValidity(reader.readDays());
    }

    public InvitationTemporaryPasswordValidity update(InvitationTemporaryPasswordValidity validity) {
        return new InvitationTemporaryPasswordValidity(writer.writeDays(validity.days()));
    }
}
