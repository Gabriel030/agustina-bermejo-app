package com.red_escuela.backend.shared.mail;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Component;

import java.util.Properties;

@Component
public class SmtpEncryptionBeanPostProcessor implements BeanPostProcessor {

    private final SmtpEncryption encryption;

    public SmtpEncryptionBeanPostProcessor(Environment environment) {
        this.encryption = SmtpEncryption.parse(environment.getProperty("app.mail.smtp.encryption"));
    }

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        if (bean instanceof JavaMailSenderImpl sender) {
            apply(sender.getJavaMailProperties());
        }
        return bean;
    }

    void apply(Properties properties) {
        properties.remove("mail.smtp.starttls.enable");
        properties.remove("mail.smtp.starttls.required");
        properties.remove("mail.smtp.ssl.enable");
        switch (encryption) {
            case STARTTLS -> {
                properties.setProperty("mail.smtp.starttls.enable", "true");
                properties.setProperty("mail.smtp.starttls.required", "true");
                properties.setProperty("mail.smtp.ssl.checkserveridentity", "true");
            }
            case SSL -> {
                properties.setProperty("mail.smtp.ssl.enable", "true");
                properties.setProperty("mail.smtp.ssl.checkserveridentity", "true");
            }
            case NONE -> {
            }
        }
    }
}
