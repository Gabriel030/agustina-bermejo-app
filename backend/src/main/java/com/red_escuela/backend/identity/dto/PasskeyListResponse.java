package com.red_escuela.backend.identity.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PasskeyListResponse(boolean requireMfaCode, boolean mfaEnabled, boolean mfaRequiredByRole, LocalDateTime expiresAt,
                                  List<PasskeyItemResponse> items) {
}
