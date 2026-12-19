package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.shared.exception.ConflictException;

public class WhatsappDailyLimitUnchangedException extends ConflictException {
    public WhatsappDailyLimitUnchangedException(int dailyLimit) {
        super("El tope diario de WhatsApp ya es " + dailyLimit);
    }
}
