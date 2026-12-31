package com.red_escuela.backend.shared.mail;

import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryEventFeed;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryStatusJob;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryStatusScheduler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PropertiesLoaderUtils;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.IOException;
import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class SmtpProviderSelectionTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner().withUserConfiguration(Beans.class);

    @Import({SmtpTransactionalEmailGateway.class, MockTransactionalEmailGateway.class,
            EmailDeliveryStatusJob.class, EmailDeliveryStatusScheduler.class, MailHourlyBudget.class})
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
    void smtpProviderSelectsOnlyTheSmtpGateway() {
        runner.withPropertyValues("app.mail.transactional.provider=smtp", "app.mail.from-address=no-responder@agustinabermejo.edu.ar")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(TransactionalEmailGateway.class);
                    assertThat(context.getBean(TransactionalEmailGateway.class)).isInstanceOf(SmtpTransactionalEmailGateway.class);
                });
    }

    @Test
    void smtpProviderStartsNoEventTrackingSoNoStatusIsInventedOrFetched() {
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
    void productionProfileDefaultsToSmtp() throws IOException {
        assertThat(PropertiesLoaderUtils.loadProperties(new ClassPathResource("application-prod.properties")))
                .containsEntry("app.mail.transactional.provider", "${TRANSACTIONAL_MAIL_PROVIDER:smtp}");
    }
}
