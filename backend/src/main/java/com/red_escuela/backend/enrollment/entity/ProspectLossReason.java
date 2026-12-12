package com.red_escuela.backend.enrollment.entity;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public enum ProspectLossReason {
    OTHER_INSTITUTION,
    NO_RESPONSE,
    SCHEDULE,
    COST,
    OTHER
}
