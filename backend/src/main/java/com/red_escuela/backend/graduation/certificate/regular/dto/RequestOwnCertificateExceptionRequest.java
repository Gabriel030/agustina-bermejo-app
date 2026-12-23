package com.red_escuela.backend.graduation.certificate.regular.dto;

import com.red_escuela.backend.graduation.certificate.regular.entity.OrganismKind;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RequestOwnCertificateExceptionRequest(@NotNull Long enrollmentId, @NotNull OrganismKind organismKind,
                                                    @NotNull @Size(max = 200) String organismReference, @NotNull @Size(max = 1000) String reason) {
}
