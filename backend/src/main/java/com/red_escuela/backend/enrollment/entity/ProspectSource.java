package com.red_escuela.backend.enrollment.entity;

import org.springframework.modulith.NamedInterface;

@NamedInterface("model")
public enum ProspectSource {
    WEB,
    INFORMATIVE_SESSION,
    SOCIAL_MEDIA,
    REFERRAL,
    WALK_IN,
    OTHER
}
