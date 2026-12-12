package com.red_escuela.backend.evaluation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AuthorizeGradeItemsRequest(@NotEmpty @Size(max = 100) List<@Valid GradePublicationSlotRequest> items) {
}
