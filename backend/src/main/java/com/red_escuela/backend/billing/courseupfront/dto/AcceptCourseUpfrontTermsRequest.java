package com.red_escuela.backend.billing.courseupfront.dto;

import jakarta.validation.constraints.Size;

public record AcceptCourseUpfrontTermsRequest(boolean termsAccepted, @Size(max = 20) String termsVersion) {
}
