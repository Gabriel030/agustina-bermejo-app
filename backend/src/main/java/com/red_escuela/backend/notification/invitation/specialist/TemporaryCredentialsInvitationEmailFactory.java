package com.red_escuela.backend.notification.invitation.specialist;

import com.red_escuela.backend.identity.api.IssuedStudentTemporaryCredentials;
import com.red_escuela.backend.notification.delivery.domain.DeliveryContent;
import com.red_escuela.backend.notification.invitation.domain.InvitationTemporaryPasswordValidity;
import com.red_escuela.backend.shared.domain.EmailAddress;
import com.red_escuela.backend.shared.mail.TransactionalEmail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.time.format.DateTimeFormatter;

@Component
public class TemporaryCredentialsInvitationEmailFactory {

    private static final String SUBJECT = "Tu acceso a la plataforma";
    private static final String LOGIN_PATH = "/login";
    private static final DateTimeFormatter EXPIRATION_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final String loginLink;

    public TemporaryCredentialsInvitationEmailFactory(@Value("${app.frontend.base-url}") String frontendBaseUrl) {
        this.loginLink = frontendBaseUrl.replaceAll("/+$", "") + LOGIN_PATH;
    }

    public DeliveryContent createAuditContent() {
        return DeliveryContent.forEmail(SUBJECT,
                "Invitación con contraseña temporal. La contraseña viaja solo en el mail y no se guarda.", null);
    }

    public TransactionalEmail createTemporaryCredentialsInvitation(IssuedStudentTemporaryCredentials credentials,
                                                                  InvitationTemporaryPasswordValidity validity) {
        String duration = describeDuration(validity);
        String expiration = credentials.expiresAt().format(EXPIRATION_FORMAT);
        String text = "Hola " + credentials.name() + ",\n\nTe creamos un acceso a la plataforma. "
                + "Tu usuario es este mismo email y tu contraseña temporal es:\n\n" + credentials.temporaryPassword()
                + "\n\nIngresá desde este enlace:\n\n" + loginLink
                + "\n\nAl entrar te vamos a pedir que elijas una contraseña propia. La temporal es de un solo uso y dura "
                + duration + " (vence el " + expiration + "): si no la usás a tiempo, pedile al instituto que te envíe una nueva."
                + "\n\nSi no esperabas este mail, podés ignorarlo.\n";
        String html = "<p>Hola " + HtmlUtils.htmlEscape(credentials.name()) + ",</p>"
                + "<p>Te creamos un acceso a la plataforma. Tu usuario es este mismo email y tu contraseña temporal es:</p>"
                + "<p style=\"font-size:22px;font-weight:bold;letter-spacing:2px;font-family:monospace;\">"
                + HtmlUtils.htmlEscape(credentials.temporaryPassword()) + "</p>"
                + "<p><a href=\"" + HtmlUtils.htmlEscape(loginLink) + "\">Ingresar a la plataforma</a></p>"
                + "<p>Al entrar te vamos a pedir que elijas una contraseña propia. La temporal es de un solo uso y dura "
                + duration + " (vence el " + expiration + "): si no la usás a tiempo, pedile al instituto que te envíe una nueva.</p>"
                + "<p>Si no esperabas este mail, podés ignorarlo.</p>";
        return new TransactionalEmail(EmailAddress.of(credentials.email()), SUBJECT, text, html);
    }

    private String describeDuration(InvitationTemporaryPasswordValidity validity) {
        return validity.days() == 1 ? "1 día" : validity.days() + " días";
    }
}
