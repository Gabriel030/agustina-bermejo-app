package com.red_escuela.backend.notification.delivery.specialist;

public class WhatsAppProviderCredentialsRejectedException extends WhatsAppProviderUnavailableException {

    public WhatsAppProviderCredentialsRejectedException(int statusCode) {
        super("Brevo refused the credentials with status " + statusCode, null);
    }
}
