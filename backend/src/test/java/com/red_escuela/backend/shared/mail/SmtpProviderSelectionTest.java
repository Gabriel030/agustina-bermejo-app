package com.red_escuela.backend.shared.mail;

import com.red_escuela.backend.notification.delivery.infrastructure.BrevoEmailDeliveryEventFeed;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryEventFeed;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryStatusJob;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryStatusScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SmtpProviderSelectionTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(Beans.class);

    @Import({SmtpTransactionalEmailGateway.class, MockTransactionalEmailGateway.class, BrevoTransactionalEmailGateway.class,
            BrevoEmailDeliveryEventFeed.class, EmailDeliveryStatusJob.class, EmailDeliveryStatusScheduler.class, MailHourlyBudget.class})
    static class Beans {
        @Bean
        JavaMailSender javaMailSender() {
            return mock(JavaMailSender.class);
        }

        @Bean
        Clock clock() {
            return Clock.systemUTC();
        }
    }

    @Test
    void smtpProviderSelectsOnlyTheSmtpGatewayAndNeedsNoBrevoApiKey() {
        runner.withPropertyValues("app.mail.transactional.provider=smtp", "app.mail.from-address=no-responder@agustinabermejo.edu.ar")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(TransactionalEmailGateway.class);
                    assertThat(context.getBean(TransactionalEmailGateway.class)).isInstanceOf(SmtpTransactionalEmailGateway.class);
                });
    }

    @Test
    void smtpProviderStartsNoBrevoEventTrackingSoNoStatusIsInventedOrFetched() {
        runner.withPropertyValues("app.mail.transactional.provider=smtp", "app.mail.from-address=no-responder@agustinabermejo.edu.ar")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(EmailDeliveryEventFeed.class);
                    assertThat(context).doesNotHaveBean(EmailDeliveryStatusJob.class);
                    assertThat(context).doesNotHaveBean(EmailDeliveryStatusScheduler.class);
                });
    }

    @Test
    void mockRemainsTheDefaultWhenNoProviderIsSet() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(TransactionalEmailGateway.class);
            assertThat(context.getBean(TransactionalEmailGateway.class)).isInstanceOf(MockTransactionalEmailGateway.class);
        });
    }

    @Test
    void brevoProviderStillFailsWithoutItsApiKey() {
        runner.withPropertyValues("app.mail.transactional.provider=brevo", "app.mail.from-address=a@example.com",
                        "app.mail.brevo.api-url=http://127.0.0.1:1", "app.mail.brevo.connect-timeout-ms=100", "app.mail.brevo.read-timeout-ms=100")
                .run(context -> assertThat(context).hasFailed());
    }
}
