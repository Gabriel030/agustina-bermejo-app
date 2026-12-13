package com.red_escuela.backend.enrollment.usecase;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentResponse;

public interface ChangeEnrollmentBillingYear {

    ProgramEnrollmentResponse change(Long programEnrollmentId, Long newTemplateId);
}
