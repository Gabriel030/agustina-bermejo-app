package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import java.util.Optional;

public interface ProgramAdmissionInvoicePort {

    Optional<Long> issueAdmissionInvoice(Long studentId, Program program, ProgramCohort cohort);
}
