package com.red_escuela.backend.crm.collection.dto;

import com.red_escuela.backend.enrollment.api.FollowUpContactKind;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.lang.Nullable;

import java.time.LocalDateTime;

public record CollectionContactResponse(Long id, FollowUpContactKind type, String note, @Nullable String authorName,
                                        LocalDateTime createdAt, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) PaymentPromiseResponse promise) {
}
