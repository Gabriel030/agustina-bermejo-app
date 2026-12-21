package com.red_escuela.backend.shared.mail;

import com.red_escuela.backend.shared.exception.CircuitOpenException;

import java.time.Duration;

public class MailHourlyLimitExceededException extends CircuitOpenException {

    public MailHourlyLimitExceededException(Duration retryAfter) {
        super("mail-hourly-limit", retryAfter);
    }
}
