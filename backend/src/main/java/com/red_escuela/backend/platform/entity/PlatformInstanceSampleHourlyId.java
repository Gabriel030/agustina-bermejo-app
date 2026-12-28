package com.red_escuela.backend.platform.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

public record PlatformInstanceSampleHourlyId(Long instituteId, LocalDateTime hourStart) implements Serializable {
}
