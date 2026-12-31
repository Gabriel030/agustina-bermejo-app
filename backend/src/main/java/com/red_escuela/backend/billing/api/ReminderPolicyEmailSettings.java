package com.red_escuela.backend.billing.api;

import java.time.LocalTime;

public record ReminderPolicyEmailSettings(LocalTime windowStart, LocalTime windowEnd, int dailyCap, String dailyCapScope) {
}
