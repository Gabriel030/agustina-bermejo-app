package com.red_escuela.backend.platform.api;

import com.red_escuela.backend.platform.entity.WhatsAppApiLimit;
import com.red_escuela.backend.platform.repository.WhatsAppApiLimitRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class WhatsAppDailyLimitResolver {

    private final WhatsAppApiLimitRepository limitRepository;
    private final int serverDefault;

    public WhatsAppDailyLimitResolver(WhatsAppApiLimitRepository limitRepository,
                                      @Value("${app.broadcast.providers.whatsapp.daily-limit:250}") int serverDefault) {
        if (serverDefault < 0) {
            throw new IllegalArgumentException("The WhatsApp daily limit cannot be negative");
        }
        this.limitRepository = limitRepository;
        this.serverDefault = serverDefault;
    }

    @Transactional(readOnly = true)
    public int current() {
        return limitRepository.findById((short) 1)
                .map(WhatsAppApiLimit::getDailyLimit)
                .orElse(serverDefault);
    }
}
