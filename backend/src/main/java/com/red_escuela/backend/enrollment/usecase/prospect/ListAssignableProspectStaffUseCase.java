package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.AssignableProspectStaffResponse;
import java.util.List;

public interface ListAssignableProspectStaffUseCase {

    List<AssignableProspectStaffResponse> listAssignableProspectStaff();
}
