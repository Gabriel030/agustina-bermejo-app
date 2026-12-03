package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.domain.ProviderReceipt;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

import java.util.List;
import java.util.Map;

@Component
@EnableConfigurationProperties(BrevoWhatsAppProperties.class)
@ConditionalOnProperty(prefix = "app.broadcast.providers.whatsapp", name = "provider", havingValue = "brevo")
public class BrevoWhatsAppProvider implements WhatsAppProvider {

    private static final Logger log = LoggerFactory.getLogger(BrevoWhatsAppProvider.class);

    private final BrevoWhatsAppClient client;
    private final BrevoWhatsAppTranslator translator;

    public BrevoWhatsAppProvider(BrevoWhatsAppClient client, BrevoWhatsAppTranslator translator) {
        this.client = client;
        this.translator = translator;
    }

    @Override
    public ProviderReceipt sendTemplate(String to, String templateName, String languageCode, List<String> variables) {
        Map<String, Object> request = translator.toSendMessageRequest(to, templateName, variables);
        BrevoRawResponse response;
        try {
            response = client.postSendMessage(request);
        } catch (ResourceAccessException failure) {
            log.warn("Brevo did not answer the WhatsApp send cause={}", failure.getCause() == null ? "unknown" : failure.getCause().getClass().getSimpleName());
            throw translator.toUnavailable(failure);
        }
        log.info("Brevo answered the WhatsApp send status={}", response.status());
        return translator.toReceipt(response);
    }
}
