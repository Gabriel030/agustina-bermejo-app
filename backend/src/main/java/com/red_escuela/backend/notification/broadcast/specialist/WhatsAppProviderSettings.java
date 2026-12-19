package com.red_escuela.backend.notification.broadcast.specialist;

import com.red_escuela.backend.platform.api.WhatsAppDailyLimitResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.function.IntSupplier;

@Component
public class WhatsAppProviderSettings {

    private final IntSupplier dailyLimit;

    @Autowired
    public WhatsAppProviderSettings(WhatsAppDailyLimitResolver dailyLimitResolver) {
        this.dailyLimit = dailyLimitResolver::current;
    }

    public WhatsAppProviderSettings(int dailyLimit) {
        if (dailyLimit < 0) {
            throw new IllegalArgumentException("The WhatsApp daily limit cannot be negative");
        }
        this.dailyLimit = () -> dailyLimit;
    }

    public int dailyLimit() {
        return dailyLimit.getAsInt();
    }
}
