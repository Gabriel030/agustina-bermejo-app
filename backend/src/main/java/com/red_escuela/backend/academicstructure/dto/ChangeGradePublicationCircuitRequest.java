package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.GradePublicationCircuit;
import jakarta.validation.constraints.NotNull;

public record ChangeGradePublicationCircuitRequest(@NotNull GradePublicationCircuit gradePublicationCircuit) {
}
