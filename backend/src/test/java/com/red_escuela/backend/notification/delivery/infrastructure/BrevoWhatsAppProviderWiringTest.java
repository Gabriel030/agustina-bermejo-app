package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.specialist.WhatsAppProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

class BrevoWhatsAppProviderWiringTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(BrevoBeans.class);

    @Import({BrevoWhatsAppProvider.class, BrevoWhatsAppClient.class, BrevoWhatsAppTranslator.class})
    static class BrevoBeans {
    }

    @Test
    void brevoProviderIsCreatedWithPropertiesBoundFromTheEnvironment() {
        runner.withPropertyValues(
                        "app.broadcast.providers.whatsapp.provider=brevo",
                        "app.broadcast.providers.whatsapp.brevo.api-url=http://127.0.0.1:1",
                        "app.broadcast.providers.whatsapp.brevo.api-key=key",
                        "app.broadcast.providers.whatsapp.brevo.sender-number=5491155550000",
                        "app.broadcast.providers.whatsapp.brevo.connect-timeout-ms=100",
                        "app.broadcast.providers.whatsapp.brevo.read-timeout-ms=100")
                .run(context -> {
                    assertThat(context).hasSingleBean(WhatsAppProvider.class);
                    assertThat(context).hasSingleBean(BrevoWhatsAppProperties.class);
                });
    }

    @Test
    void noProviderBeanExistsWhenTheProviderIsNone() {
        runner.withPropertyValues("app.broadcast.providers.whatsapp.provider=none")
                .run(context -> assertThat(context).doesNotHaveBean(WhatsAppProvider.class));
    }
}
