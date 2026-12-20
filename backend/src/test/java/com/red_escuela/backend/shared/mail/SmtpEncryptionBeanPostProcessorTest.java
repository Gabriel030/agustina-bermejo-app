package com.red_escuela.backend.shared.mail;

import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SmtpEncryptionBeanPostProcessorTest {

    private JavaMailSenderImpl process(String encryption) {
        MockEnvironment environment = new MockEnvironment();
        if (encryption != null) {
            environment.setProperty("app.mail.smtp.encryption", encryption);
        }
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.getJavaMailProperties().setProperty("mail.smtp.starttls.enable", "false");
        new SmtpEncryptionBeanPostProcessor(environment).postProcessBeforeInitialization(sender, "mailSender");
        return sender;
    }

    @Test
    void port587UsesRequiredStarttlsWithServerIdentityCheckByDefault() {
        JavaMailSenderImpl sender = process(null);

        assertThat(sender.getJavaMailProperties()).containsEntry("mail.smtp.starttls.enable", "true")
                .containsEntry("mail.smtp.starttls.required", "true")
                .containsEntry("mail.smtp.ssl.checkserveridentity", "true")
                .doesNotContainKey("mail.smtp.ssl.enable");
    }

    @Test
    void port465UsesImplicitSslWithServerIdentityCheck() {
        JavaMailSenderImpl sender = process("ssl");

        assertThat(sender.getJavaMailProperties()).containsEntry("mail.smtp.ssl.enable", "true")
                .containsEntry("mail.smtp.ssl.checkserveridentity", "true")
                .doesNotContainKey("mail.smtp.starttls.enable");
    }

    @Test
    void noneTurnsEveryEncryptionOptionOff() {
        JavaMailSenderImpl sender = process("none");

        assertThat(sender.getJavaMailProperties()).doesNotContainKeys("mail.smtp.starttls.enable", "mail.smtp.ssl.enable");
    }

    @Test
    void anUnknownEncryptionFailsAtStartup() {
        assertThatThrownBy(() -> process("tls13")).isInstanceOf(IllegalArgumentException.class);
    }
}
