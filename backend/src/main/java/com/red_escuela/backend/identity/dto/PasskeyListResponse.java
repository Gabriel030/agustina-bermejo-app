package com.red_escuela.backend.identity.dto;

import java.util.List;

public record PasskeyListResponse(boolean requireMfaCode, boolean mfaEnabled, boolean mfaRequiredByRole,
                                  List<PasskeyItemResponse> items) {
}
