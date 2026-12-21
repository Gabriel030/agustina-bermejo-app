package com.red_escuela.backend.crm.collection.dto;

import com.red_escuela.backend.enrollment.api.FollowUpContactKind;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.lang.Nullable;

public record RegisterCollectionContactRequest(@NotNull FollowUpContactKind type, @NotBlank @Size(max = 2000) String note,
                                               @Valid @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) PaymentPromiseRequest promise) {
}
