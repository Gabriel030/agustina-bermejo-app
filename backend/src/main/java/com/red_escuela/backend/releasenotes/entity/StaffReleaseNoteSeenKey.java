package com.red_escuela.backend.releasenotes.entity;

import java.io.Serializable;

public record StaffReleaseNoteSeenKey(Long personId, String role) implements Serializable {
}
