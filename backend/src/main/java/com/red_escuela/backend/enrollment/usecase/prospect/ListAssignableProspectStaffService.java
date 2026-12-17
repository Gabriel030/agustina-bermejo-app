package com.red_escuela.backend.enrollment.usecase.prospect;

import com.red_escuela.backend.enrollment.dto.AssignableProspectStaffResponse;
import com.red_escuela.backend.enrollment.service.ProspectAssignableStaffReader;
import com.red_escuela.backend.shared.UseCase;
import java.util.List;

@UseCase
public class ListAssignableProspectStaffService implements ListAssignableProspectStaffUseCase {

    private final ProspectAssignableStaffReader prospectAssignableStaffReader;

    public ListAssignableProspectStaffService(ProspectAssignableStaffReader prospectAssignableStaffReader) {
        this.prospectAssignableStaffReader = prospectAssignableStaffReader;
    }

    @Override
    public List<AssignableProspectStaffResponse> listAssignableProspectStaff() {
        return prospectAssignableStaffReader.list();
    }
}
