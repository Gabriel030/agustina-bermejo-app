package com.red_escuela.backend.billing.api;

import java.time.LocalTime;

public record ReminderPolicyWindow(LocalTime start, LocalTime end) {
}
